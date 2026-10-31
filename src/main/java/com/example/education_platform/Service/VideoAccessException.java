package com.example.education_platform.Service;

// 403 with a code the frontend can react to: PREREQUISITES_MISSING, PLAYBACK_LINK_INVALID, NOT_YOUR_VIDEO
public class VideoAccessException extends RuntimeException {
    private final String code;

    public VideoAccessException(String code, String message) {
        super(message);
        this.code = code;
    }

    public String getCode() {
        return code;
    }
}
