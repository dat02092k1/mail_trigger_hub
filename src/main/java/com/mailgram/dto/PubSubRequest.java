package com.mailgram.dto;

import lombok.Data;
import java.util.Base64;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

@Data
@JsonIgnoreProperties(ignoreUnknown = true)
public class PubSubRequest {
    private Message message;
    private String subscription;

    @Data
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class Message {
        private String data;
        private String messageId;
        private String publishTime;

        public String getDecodedData() {
            if (data == null)
                return null;
            return new String(Base64.getDecoder().decode(data));
        }
    }
}
