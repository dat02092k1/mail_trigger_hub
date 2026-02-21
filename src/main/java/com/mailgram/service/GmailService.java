package com.mailgram.service;

import com.google.api.client.googleapis.javanet.GoogleNetHttpTransport;
import com.google.api.client.json.gson.GsonFactory;
import com.google.api.services.gmail.Gmail;
import com.google.api.services.gmail.model.Message;
import com.google.api.services.gmail.model.MessagePartHeader;
import com.google.auth.http.HttpCredentialsAdapter;
import com.google.auth.oauth2.UserCredentials;
import jakarta.annotation.PostConstruct;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.security.GeneralSecurityException;
import java.util.List;

@Service
@Slf4j
public class GmailService {

    @Value("${google.client-id}")
    private String clientId;

    @Value("${google.client-secret}")
    private String clientSecret;

    @Value("${google.refresh-token}")
    private String refreshToken;

    @Value("${app.filter.sender:}")
    private String filterSender;

    private Gmail gmailService;

    @PostConstruct
    public void init() throws IOException, GeneralSecurityException {
        UserCredentials credentials = UserCredentials.newBuilder()
                .setClientId(clientId)
                .setClientSecret(clientSecret)
                .setRefreshToken(refreshToken)
                .build();

        this.gmailService = new Gmail.Builder(
                GoogleNetHttpTransport.newTrustedTransport(),
                GsonFactory.getDefaultInstance(),
                new HttpCredentialsAdapter(credentials))
                .setApplicationName("MailGram")
                .build();

        log.info("Gmail Service initialized with OAuth2 Refresh Token Flow.");
    }

    public void processLatestMessages(Long historyId) {
        try {
            // In a real production app, you would use history().list() with the historyId
            // to get exactly what changed. For simplicity and reliability in this example,
            // we'll fetch the most recent message.

            List<Message> messages = gmailService.users().messages().list("me")
                    .setMaxResults(1L)
                    .execute()
                    .getMessages();

            if (messages == null || messages.isEmpty()) {
                log.info("No messages found.");
                return;
            }

            for (Message msgRef : messages) {
                // Đổi sang format "full" để lấy toàn bộ nội dung (Body).
                // LƯU Ý: Bạn cần refresh_token có scope gmail.readonly hoặc gmail.modify
                Message message = gmailService.users().messages().get("me", msgRef.getId())
                        .setFormat("full")
                        .execute();
                processMessage(message);
            }
        } catch (IOException e) {
            log.error("Error fetching gmail messages: ", e);
        }
    }

    private void processMessage(Message message) {
        String from = getHeader(message, "From");
        String subject = getHeader(message, "Subject");

        // Lấy nội dung mail (Body)
        String body = getEmailBody(message);

        log.info("Processing mail - From: {}, Subject: {}", from, subject);
        log.info("Content Preview: {}", body.length() > 100 ? body.substring(0, 100) + "..." : body);

        if (filterSender != null && !filterSender.isEmpty()) {
            if (!from.toLowerCase().contains(filterSender.toLowerCase())) {
                log.info("Skipping mail from {} as it doesn't match filter {}", from, filterSender);
                return;
            }
        }

        // Logic xử lý email ở đây
        log.info("HOORAY! Message Content: \n{}", body);
        // Do something... save to DB, send to another service, etc.
        // step 1: save to db (save record & maybe snapshot for outbox)
        // step 2: send spring event for async process write to gg sheet or create schedule job to query to db and write to gg sheet
    }

    private String getEmailBody(Message message) {
        StringBuilder body = new StringBuilder();
        try {
            if (message.getPayload().getParts() != null) {
                getParts(message.getPayload().getParts(), body);
            } else if (message.getPayload().getBody() != null) {
                // Trường hợp mail đơn giản (không có MIME parts)
                String data = message.getPayload().getBody().getData();
                if (data != null) {
                    body.append(new String(java.util.Base64.getUrlDecoder().decode(data)));
                }
            }
        } catch (Exception e) {
            log.error("Could not parse body: {}", e.getMessage());
        }
        return body.toString();
    }

    private void getParts(List<com.google.api.services.gmail.model.MessagePart> parts, StringBuilder body) {
        if (parts == null)
            return;
        for (var part : parts) {
            if (part.getMimeType().equals("text/plain") && part.getBody().getData() != null) {
                body.append(new String(java.util.Base64.getUrlDecoder().decode(part.getBody().getData())));
            } else if (part.getParts() != null) {
                getParts(part.getParts(), body);
            }
        }
    }

    private String getHeader(Message message, String name) {
        if (message.getPayload() == null || message.getPayload().getHeaders() == null) {
            return "";
        }
        List<MessagePartHeader> headers = message.getPayload().getHeaders();
        for (MessagePartHeader header : headers) {
            if (header.getName().equalsIgnoreCase(name)) {
                return header.getValue();
            }
        }
        return "";
    }
}
