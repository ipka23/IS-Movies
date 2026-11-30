package ru.ifmo.is.backend.service;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.transaction.Transactional;
import jakarta.ws.rs.BadRequestException;
import jakarta.ws.rs.ClientErrorException;
import ru.ifmo.is.backend.repository.AccountRepository;

import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;
import java.io.Serializable;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.HexFormat;
import java.util.regex.Pattern;

@ApplicationScoped
public class AccountService {
    private static final HexFormat HEX = HexFormat.of();
    private static final Pattern LOGIN = Pattern.compile("[A-Za-z0-9_.-]{1,100}");
    private static final SecureRandom RANDOM = new SecureRandom();

    @Inject
    private AccountRepository repository;

    public record Identity(String login, String role) implements Serializable {}

    @Transactional
    public Identity register(String login, String password) {
        if (login == null || !LOGIN.matcher(login).matches()) {
            throw new BadRequestException("Логин должен содержать от 1 до 100 латинских букв, цифр, точек, дефисов или знаков подчёркивания");
        }
        if (password == null || password.isEmpty() || password.length() > 1024) {
            throw new BadRequestException("Введите пароль длиной от 1 до 1024 символов");
        }

        byte[] salt = new byte[16];
        RANDOM.nextBytes(salt);
        String passwordHash = HEX.formatHex(hash(password, salt));
        if (!repository.insertUser(login, HEX.formatHex(salt), passwordHash)) {
            throw new ClientErrorException("Этот логин уже занят", 409);
        }
        return new Identity(login, "USER");
    }

    public Identity login(String login, String password) {
        if (login == null || password == null || login.length() > 100 || password.length() > 1024) {
            return null;
        }
        var credentials = repository.findCredentials(login).orElse(null);
        if (credentials == null) {
            return null;
        }
        byte[] actual = hash(password, HEX.parseHex(credentials.salt()));
        byte[] expected = HEX.parseHex(credentials.hash());
        return MessageDigest.isEqual(actual, expected) ? new Identity(login, credentials.role()) : null;
    }

    private static byte[] hash(String password, byte[] salt) {
        var spec = new PBEKeySpec(password.toCharArray(), salt, 600_000, 256);
        try {
            return SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).getEncoded();
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException(e);
        } finally {
            spec.clearPassword();
        }
    }
}
