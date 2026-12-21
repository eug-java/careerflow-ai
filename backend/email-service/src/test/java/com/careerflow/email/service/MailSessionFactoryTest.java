package com.careerflow.email.service;

import com.careerflow.email.entity.EmailAccountEntity;
import jakarta.mail.MessagingException;
import jakarta.mail.Session;
import org.junit.jupiter.api.Test;

import java.util.Properties;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class MailSessionFactoryTest {

    private final MailSessionFactory factory = new MailSessionFactory();

    @Test
    void createImapSessionShouldConfigureStoreProperties() {
        EmailAccountEntity account = account(true);

        Session session = factory.createImapSession(account, "password");

        assertThat(session.getProperty("mail.store.protocol")).isEqualTo("imaps");
        assertThat(session.getProperty("mail.imaps.host")).isEqualTo("imap.gmail.com");
        assertThat(session.getProperty("mail.imaps.port")).isEqualTo("993");
    }

    @Test
    void createSmtpSessionShouldConfigureTransportProperties() {
        EmailAccountEntity account = account(true);

        Session session = factory.createSmtpSession(account, "password");

        assertThat(session.getProperty("mail.transport.protocol")).isEqualTo("smtp");
        assertThat(session.getProperty("mail.smtp.host")).isEqualTo("smtp.gmail.com");
        assertThat(session.getProperty("mail.smtp.auth")).isEqualTo("true");
        assertThat(session.getProperty("mail.smtp.starttls.enable")).isEqualTo("true");
    }

    @Test
    void createSessionsShouldHonorDisabledSsl() {
        EmailAccountEntity account = account(false);

        Session imap = factory.createImapSession(account, "password");
        Session smtp = factory.createSmtpSession(account, "password");

        assertThat(imap.getProperty("mail.imaps.ssl.enable")).isEqualTo("false");
        assertThat(smtp.getProperty("mail.smtp.starttls.enable")).isEqualTo("false");
        assertThat(smtp.requestPasswordAuthentication(null, 0, null, null, null).getUserName())
                .isEqualTo("user@gmail.com");
    }

    @Test
    void connectImapStoreFailsForUnreachableHost() {
        EmailAccountEntity account = account(true);
        account.update("user@gmail.com", "127.0.0.1", 1, "smtp.gmail.com", 587, true, "encrypted");
        Properties properties = new Properties();
        properties.put("mail.store.protocol", "imaps");
        properties.put("mail.imaps.connectiontimeout", "200");
        properties.put("mail.imaps.timeout", "200");
        Session session = Session.getInstance(properties);

        assertThatThrownBy(() -> factory.connectImapStore(session, account, "password"))
                .isInstanceOf(MessagingException.class);
    }

    @Test
    void connectImapStoreReturnsStoreAfterSuccessfulLogin() throws Exception {
        java.nio.file.Path keystore = java.nio.file.Files.createTempFile("careerflow-imap", ".p12");
        java.nio.file.Files.deleteIfExists(keystore);
        Process keytool = new ProcessBuilder(
                "keytool", "-genkeypair", "-alias", "imap", "-keyalg", "RSA", "-keysize", "2048",
                "-validity", "1", "-storetype", "PKCS12", "-keystore", keystore.toString(),
                "-storepass", "changeit", "-keypass", "changeit", "-dname", "CN=localhost", "-noprompt"
        ).redirectOutput(ProcessBuilder.Redirect.DISCARD).redirectError(ProcessBuilder.Redirect.DISCARD).start();
        assertThat(keytool.waitFor()).isZero();

        java.security.KeyStore store = java.security.KeyStore.getInstance("PKCS12");
        try (var input = java.nio.file.Files.newInputStream(keystore)) {
            store.load(input, "changeit".toCharArray());
        }
        javax.net.ssl.KeyManagerFactory keys = javax.net.ssl.KeyManagerFactory.getInstance(
                javax.net.ssl.KeyManagerFactory.getDefaultAlgorithm()
        );
        keys.init(store, "changeit".toCharArray());
        javax.net.ssl.SSLContext ssl = javax.net.ssl.SSLContext.getInstance("TLS");
        ssl.init(keys.getKeyManagers(), null, null);

        try (javax.net.ssl.SSLServerSocket server = (javax.net.ssl.SSLServerSocket) ssl.getServerSocketFactory()
                .createServerSocket(0)) {
            Thread acceptor = new Thread(() -> serveImapLogin(server));
            acceptor.setDaemon(true);
            acceptor.start();

            EmailAccountEntity account = account(true);
            account.update(
                    "user@gmail.com",
                    "127.0.0.1",
                    server.getLocalPort(),
                    "smtp.gmail.com",
                    587,
                    true,
                    "encrypted"
            );
            Properties properties = new Properties();
            properties.put("mail.store.protocol", "imaps");
            properties.put("mail.imaps.ssl.trust", "*");
            properties.put("mail.imaps.ssl.checkserveridentity", "false");
            properties.put("mail.imaps.connectiontimeout", "3000");
            properties.put("mail.imaps.timeout", "3000");
            Session session = Session.getInstance(properties);

            var imapStore = factory.connectImapStore(session, account, "password");
            assertThat(imapStore.isConnected()).isTrue();
            imapStore.close();
        } finally {
            java.nio.file.Files.deleteIfExists(keystore);
        }
    }

    private static void serveImapLogin(javax.net.ssl.SSLServerSocket server) {
        try (java.net.Socket socket = server.accept()) {
            var reader = new java.io.BufferedReader(new java.io.InputStreamReader(
                    socket.getInputStream(),
                    java.nio.charset.StandardCharsets.US_ASCII
            ));
            var writer = socket.getOutputStream();
            writer.write("* OK IMAP4rev1 ready\r\n".getBytes(java.nio.charset.StandardCharsets.US_ASCII));
            writer.flush();
            String line;
            while ((line = reader.readLine()) != null) {
                String tag = line.split(" ", 2)[0];
                String upper = line.toUpperCase(java.util.Locale.ROOT);
                if (upper.contains("CAPABILITY")) {
                    writer.write("* CAPABILITY IMAP4rev1\r\n".getBytes(java.nio.charset.StandardCharsets.US_ASCII));
                    writer.write((tag + " OK CAPABILITY completed\r\n").getBytes(java.nio.charset.StandardCharsets.US_ASCII));
                } else if (upper.contains("LOGIN") || upper.contains("AUTHENTICATE")) {
                    writer.write((tag + " OK LOGIN completed\r\n").getBytes(java.nio.charset.StandardCharsets.US_ASCII));
                } else if (upper.contains("LOGOUT")) {
                    writer.write("* BYE\r\n".getBytes(java.nio.charset.StandardCharsets.US_ASCII));
                    writer.write((tag + " OK LOGOUT completed\r\n").getBytes(java.nio.charset.StandardCharsets.US_ASCII));
                    writer.flush();
                    return;
                } else {
                    writer.write((tag + " OK completed\r\n").getBytes(java.nio.charset.StandardCharsets.US_ASCII));
                }
                writer.flush();
            }
        } catch (Exception ignored) {
            // The client closes the socket after the assertion.
        }
    }

    private EmailAccountEntity account(boolean useSsl) {
        return new EmailAccountEntity(
                UUID.randomUUID(),
                UUID.randomUUID(),
                "user@gmail.com",
                "imap.gmail.com",
                993,
                "smtp.gmail.com",
                587,
                useSsl,
                "encrypted"
        );
    }
}
