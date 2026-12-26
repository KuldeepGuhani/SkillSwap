package com.skillswap.auth.service;

import com.skillswap.auth.entity.AccountLink.Purpose;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Async;
import org.springframework.scheduling.annotation.EnableAsync;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionalEventListener;
import tools.jackson.databind.ObjectMapper;
import java.net.URI;
import java.net.http.*;
import java.nio.file.*;
import java.time.Duration;
import java.util.Map;

@org.springframework.boot.autoconfigure.condition.ConditionalOnProperty(name="skillswap.account-links", havingValue="true")
@Component
@EnableAsync
public class AccountMail {
    public record Delivery(String email, Purpose purpose, String token) {
        @Override public String toString() { return "Account mail " + purpose; }
    }
    private static final Logger log = LoggerFactory.getLogger(AccountMail.class);
    private final ObjectMapper json;
    private final String base, script, secret, outbox;

    public AccountMail(ObjectMapper json, @Value("${skillswap.base-url:http://localhost:5173}") String base,
                       @Value("${skillswap.mail-url:}") String script, @Value("${skillswap.mail-secret:}") String secret,
                       @Value("${skillswap.outbox:.local-mail}") String outbox) {
        this.json=json;
        this.base=base;
        this.script=script;
        this.secret=secret;
        this.outbox=outbox;
        if (!script.isBlank() && (!script.startsWith("https://script.google.com/macros/s/") || secret.length()<32
                || !base.startsWith("https://"))) throw new IllegalStateException("Check mail configuration");
        if (script.isBlank() && outbox.isBlank()) throw new IllegalStateException("Configure email delivery");
    }

    @Async
    @TransactionalEventListener
    public void send(Delivery mail) {
        try {
            boolean reset = mail.purpose()==Purpose.RESET;
            String path = reset ? "/reset-password" : "/verify-email";
            if (script.isBlank()) {
                Path dir = Files.createDirectories(Path.of(outbox));
                Path file = Files.createTempFile(dir,mail.purpose()+"-", ".txt");
                Files.writeString(file, mail.email()+"\n"+base+path+"#"+mail.token()+"\n");
                return;
            }
            String body = json.writeValueAsString(Map.of("secret",secret,"email",mail.email(),
                    "purpose",mail.purpose().name(),"token",mail.token()));
            var request = HttpRequest.newBuilder(URI.create(script)).timeout(Duration.ofSeconds(20))
                    .header("Content-Type","application/json").POST(HttpRequest.BodyPublishers.ofString(body)).build();
            var result = HttpClient.newBuilder().followRedirects(HttpClient.Redirect.NORMAL).build()
                    .send(request,HttpResponse.BodyHandlers.ofString());
            if (result.statusCode()!=200 || !result.body().strip().equals("sent")) {
                log.warn("Account mail delivery was not confirmed");
            }
        } catch (Exception e) {
            if(e instanceof InterruptedException) Thread.currentThread().interrupt();
            log.warn("Account mail unavailable ({})",e.getClass().getSimpleName());
        }
    }
}
