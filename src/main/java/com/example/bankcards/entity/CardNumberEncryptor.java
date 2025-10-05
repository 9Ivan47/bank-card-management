package com.example.bankcards.entity;

import com.example.bankcards.util.EncryptionUtil;
import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.ApplicationContext;
import org.springframework.stereotype.Component;

import jakarta.annotation.PostConstruct;

@Component
@Converter
public class CardNumberEncryptor implements AttributeConverter<String, String> {

    private static EncryptionUtil staticEncryptionUtil;

    @Autowired
    private EncryptionUtil encryptionUtil;

    @Autowired
    private ApplicationContext applicationContext;

    @PostConstruct
    private void init() {
        staticEncryptionUtil = encryptionUtil;
    }

    @Override
    public String convertToDatabaseColumn(String attribute) {
        if (attribute == null) return null;
        try {
            // Используем статическую ссылку
            return staticEncryptionUtil.encrypt(attribute);
        } catch (Exception e) {
            throw new RuntimeException("Error encrypting card number", e);
        }
    }

    @Override
    public String convertToEntityAttribute(String dbData) {
        if (dbData == null) return null;
        try {
            // Используем статическую ссылку
            return staticEncryptionUtil.decrypt(dbData);
        } catch (Exception e) {
            throw new RuntimeException("Error decrypting card number", e);
        }
    }
}