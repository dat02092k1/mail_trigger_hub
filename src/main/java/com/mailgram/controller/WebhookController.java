package com.mailgram.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.mailgram.dto.GmailNotification;
import com.mailgram.dto.PubSubRequest;
import com.mailgram.service.GmailService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/webhook")
@RequiredArgsConstructor
@Slf4j
public class WebhookController {

    private final GmailService gmailService;
    private final ObjectMapper objectMapper;

    @PostMapping("/gmail")
    public ResponseEntity<String> handleGmailPush(@RequestBody PubSubRequest request) {
        try {
            String decodedData = request.getMessage().getDecodedData();
            log.info("Received Pub/Sub push: {}", decodedData);

            GmailNotification notification = objectMapper.readValue(decodedData, GmailNotification.class);

            // Trigger processing
            gmailService.processLatestMessages(notification.getHistoryId());

            return ResponseEntity.ok("ACK");
        } catch (Exception e) {
            log.error("Error processing webhook: ", e);
            // Return 200 even on error to prevent Pub/Sub from retrying indefinitely
            // if it's a permanent error. Or return 500 if you want retries.
            return ResponseEntity.status(500).body("Error");
        }
    }
}
