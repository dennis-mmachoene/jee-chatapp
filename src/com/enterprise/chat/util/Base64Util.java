package com.enterprise.chat.util;

import java.util.Base64;

public class Base64Util {
    
    public static String encode(byte[] data) {
        return Base64.getEncoder().encodeToString(data);
    }
    
    public static byte[] decode(String base64String) {
        return Base64.getDecoder().decode(base64String);
    }
    
    public static boolean isValidBase64(String base64String) {
        try {
            Base64.getDecoder().decode(base64String);
            return true;
        } catch (IllegalArgumentException e) {
            return false;
        }
    }
}