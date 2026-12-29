package lsfusion.tests;

import org.junit.Assert;

import javax.mail.MessagingException;
import javax.mail.Multipart;
import javax.mail.Part;
import javax.mail.Session;
import javax.mail.internet.MimeMessage;
import java.io.BufferedReader;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.io.Writer;
import java.net.ServerSocket;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Properties;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;

// an smtp server that keeps the subject and the text of each message it is sent, the names of its files too, by recipient
class MailServer implements AutoCloseable {
    // by freePorts : not a port a server of the other fork is about to take
    private final ServerSocket socket = new ServerSocket(TestServer.freePorts(1)[0]);
    private final Map<String, BlockingQueue<String>> mails = new ConcurrentHashMap<>();
    // the recipients of the mails whose connection the sender has ended
    private final BlockingQueue<String> quits = new LinkedBlockingQueue<>();

    MailServer() throws IOException {
        Thread thread = new Thread(this::serve, "test mail server");
        thread.setDaemon(true);
        thread.start();
    }

    int port() {
        return socket.getLocalPort();
    }

    String take(String recipient) throws InterruptedException {
        String mail = poll(recipient, 60_000);
        Assert.assertNotNull("no mail to " + recipient, mail);
        return mail;
    }

    String poll(String recipient, long millis) throws InterruptedException {
        return queue(recipient).poll(millis, TimeUnit.MILLISECONDS);
    }

    // for the tests that send a mail each and wait for it, so what was ended before it is of no more interest
    void awaitQuit(String recipient) throws InterruptedException {
        String quit;
        do {
            quit = quits.poll(10, TimeUnit.SECONDS);
            Assert.assertNotNull("the connection of the mail to " + recipient + " was not ended", quit);
        } while (!quit.equalsIgnoreCase(recipient));
    }

    private BlockingQueue<String> queue(String recipient) {
        return mails.computeIfAbsent(recipient.toLowerCase(Locale.ROOT), r -> new LinkedBlockingQueue<>());
    }

    // a connection each in a thread of its own : a mail sent while another is on its way does not wait for it
    private void serve() {
        while (!socket.isClosed()) {
            try {
                Socket client = socket.accept();
                Thread thread = new Thread(() -> {
                    try (client) {
                        client.setSoTimeout(60_000);
                        session(client);
                    } catch (IOException e) {
                        // the client went away
                    }
                }, "test mail connection");
                thread.setDaemon(true);
                thread.start();
            } catch (IOException e) {
                // closed
            }
        }
    }

    // every command is answered as done
    private void session(Socket client) throws IOException {
        BufferedReader in = new BufferedReader(new InputStreamReader(client.getInputStream(), StandardCharsets.ISO_8859_1));
        Writer out = new OutputStreamWriter(client.getOutputStream(), StandardCharsets.ISO_8859_1);
        reply(out, "220 test");
        List<String> recipients = new ArrayList<>();
        List<String> mailed = new ArrayList<>();
        String line;
        while ((line = in.readLine()) != null) {
            String command = line.toUpperCase(Locale.ROOT);
            if (command.startsWith("RCPT TO:")) {
                recipients.add(line.substring("RCPT TO:".length()).trim().replaceAll("^<|>$", ""));
                reply(out, "250 ok");
            } else if (command.equals("DATA")) {
                reply(out, "354 go on");
                StringBuilder message = new StringBuilder();
                while ((line = in.readLine()) != null && !line.equals("."))
                    message.append(line.startsWith(".") ? line.substring(1) : line).append("\r\n");
                String text;
                try {
                    text = text(message.toString());
                } catch (IOException e) { // for the test waiting for the mail to show
                    text = "the message could not be read: " + e + "\n" + message;
                }
                for (String recipient : recipients)
                    queue(recipient).add(text);
                mailed.addAll(recipients);
                recipients.clear();
                reply(out, "250 ok");
            } else if (command.equals("QUIT")) {
                reply(out, "221 bye");
                quits.addAll(mailed);
                return;
            } else
                reply(out, "250 ok");
        }
    }

    private static void reply(Writer out, String reply) throws IOException {
        out.write(reply + "\r\n");
        out.flush();
    }

    // the subject on a line of its own, then the decoded text of all the parts of a message
    private static String text(String message) throws IOException {
        try {
            MimeMessage mail = new MimeMessage(Session.getInstance(new Properties()), new ByteArrayInputStream(message.getBytes(StandardCharsets.ISO_8859_1)));
            return mail.getSubject() + "\n" + text(mail);
        } catch (MessagingException e) {
            throw new IOException(e);
        }
    }

    private static String text(Part part) throws MessagingException, IOException {
        if (part.getFileName() != null)
            return "[" + part.getFileName() + " " + new String(part.getInputStream().readAllBytes(), StandardCharsets.UTF_8) + "]";
        Object content = part.getContent();
        if (!(content instanceof Multipart))
            return String.valueOf(content);
        Multipart parts = (Multipart) content;
        StringBuilder text = new StringBuilder();
        for (int i = 0; i < parts.getCount(); i++)
            text.append(text(parts.getBodyPart(i)));
        return text.toString();
    }

    @Override
    public void close() throws IOException {
        socket.close();
    }
}
