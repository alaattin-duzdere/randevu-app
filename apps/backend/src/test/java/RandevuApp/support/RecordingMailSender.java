package RandevuApp.support;

import jakarta.mail.internet.MimeMessage;
import org.springframework.mail.MailException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSenderImpl;

import java.util.Arrays;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

public class RecordingMailSender extends JavaMailSenderImpl {

    private final List<MimeMessage> sentMimeMessages = new CopyOnWriteArrayList<>();
    private final List<SimpleMailMessage> sentSimpleMessages = new CopyOnWriteArrayList<>();

    @Override
    protected void doSend(MimeMessage[] mimeMessages, Object[] originalMessages) throws MailException {
        if (mimeMessages != null) {
            sentMimeMessages.addAll(Arrays.asList(mimeMessages));
        }
    }

    @Override
    public void send(SimpleMailMessage... simpleMessages) throws MailException {
        if (simpleMessages != null) {
            sentSimpleMessages.addAll(Arrays.asList(simpleMessages));
        }
    }

    public List<MimeMessage> getSentMimeMessages() {
        return List.copyOf(sentMimeMessages);
    }

    public List<SimpleMailMessage> getSentSimpleMessages() {
        return List.copyOf(sentSimpleMessages);
    }

    public void clear() {
        sentMimeMessages.clear();
        sentSimpleMessages.clear();
    }
}
