package com.mailgram.dto;

import lombok.Data;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

@Data
@JsonIgnoreProperties(ignoreUnknown = true)
public class GmailNotification {
    private String emailAddress;
    private Long historyId;
}
