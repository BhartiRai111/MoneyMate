package com.moneymate.auth.service;

import com.moneymate.config.AppProperties;
import java.time.Instant;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;

@Service
@ConditionalOnProperty(name = "app.mail.enabled", havingValue = "true")
public class SmtpEmailService implements EmailService {

    private final JavaMailSender mailSender;
    private final AppProperties props;

    public SmtpEmailService(JavaMailSender mailSender, AppProperties props) {
        this.mailSender = mailSender;
        this.props = props;
    }

    @Override
    public void sendOtp(String to, String name, String otp, String purpose, long validMinutes) {
        boolean reset = "PASSWORD_RESET".equals(purpose);
        String subject = reset ? "MoneyMate password reset code" : "Verify your MoneyMate email";
        String text = "Hi " + name + ",\n\n"
                + "Your MoneyMate " + (reset ? "password reset" : "verification") + " code is: " + otp + "\n"
                + "It is valid for " + validMinutes + " minutes. If you did not request it, ignore this email.\n";
        send(to, subject, text);
    }

    @Override
    public void sendSecurityAlert(String to, String name, Instant lockedUntil) {
        send(to, "MoneyMate security alert",
                "Hi " + name + ",\n\nThere were several wrong password attempts on your MoneyMate account, "
                        + "so login is locked until " + lockedUntil + ".\n"
                        + "If this was not you, reset your password using 'Forgot password'.\n");
    }

    private void send(String to, String subject, String text) {
        SimpleMailMessage message = new SimpleMailMessage();
        message.setFrom(props.mail().from());
        message.setTo(to);
        message.setSubject(subject);
        message.setText(text);
        mailSender.send(message);
    }
}
