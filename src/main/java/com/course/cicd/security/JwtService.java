package com.course.cicd.security;

import com.course.cicd.config.CourseProperties;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Base64;
import java.util.Optional;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import org.springframework.stereotype.Service;

@Service
public class JwtService {
    private final CourseProperties properties;
    private final Base64.Encoder encoder = Base64.getUrlEncoder().withoutPadding();
    private final Base64.Decoder decoder = Base64.getUrlDecoder();

    public JwtService(CourseProperties properties) {
        this.properties = properties;
    }

    public String createToken(Long userId, String username) {
        long exp = Instant.now().plusSeconds(properties.getJwtExpirationMinutes() * 60).getEpochSecond();
        String header = "{\"alg\":\"HS256\",\"typ\":\"JWT\"}";
        String payload = "{\"sub\":\"" + userId + "\",\"username\":\"" + escape(username) + "\",\"exp\":" + exp + "}";
        String signingInput = encode(header) + "." + encode(payload);
        return signingInput + "." + sign(signingInput);
    }

    public Optional<CurrentUser> parseToken(String token) {
        try {
            String[] parts = token.split("\\.");
            if (parts.length != 3) {
                return Optional.empty();
            }
            String signingInput = parts[0] + "." + parts[1];
            if (!constantTimeEquals(parts[2], sign(signingInput))) {
                return Optional.empty();
            }
            String payload = new String(decoder.decode(parts[1]), StandardCharsets.UTF_8);
            long exp = Long.parseLong(extract(payload, "exp"));
            if (Instant.now().getEpochSecond() > exp) {
                return Optional.empty();
            }
            return Optional.of(new CurrentUser(Long.parseLong(extract(payload, "sub")), extract(payload, "username")));
        } catch (RuntimeException ex) {
            return Optional.empty();
        }
    }

    private String encode(String json) {
        return encoder.encodeToString(json.getBytes(StandardCharsets.UTF_8));
    }

    private String sign(String signingInput) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(properties.getJwtSecret().getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
            return encoder.encodeToString(mac.doFinal(signingInput.getBytes(StandardCharsets.UTF_8)));
        } catch (Exception ex) {
            throw new IllegalStateException("Unable to sign JWT", ex);
        }
    }

    private boolean constantTimeEquals(String a, String b) {
        if (a.length() != b.length()) {
            return false;
        }
        int result = 0;
        for (int i = 0; i < a.length(); i++) {
            result |= a.charAt(i) ^ b.charAt(i);
        }
        return result == 0;
    }

    private String extract(String json, String key) {
        String quotedKey = "\"" + key + "\":";
        int start = json.indexOf(quotedKey);
        if (start < 0) {
            throw new IllegalArgumentException("Missing JWT claim: " + key);
        }
        start += quotedKey.length();
        if (json.charAt(start) == '"') {
            int end = json.indexOf('"', start + 1);
            return json.substring(start + 1, end).replace("\\\"", "\"").replace("\\\\", "\\");
        }
        int end = json.indexOf(',', start);
        if (end < 0) {
            end = json.indexOf('}', start);
        }
        return json.substring(start, end);
    }

    private String escape(String value) {
        return value.replace("\\", "\\\\").replace("\"", "\\\"");
    }
}
