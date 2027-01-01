package com.example.ec.customer.auth;

import com.example.ec.common.InvalidRefreshTokenException;
import com.example.ec.common.RandomToken;
import java.time.Duration;
import java.time.Instant;
import java.util.Optional;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service // 処理係としてSpringに登録する
public class RefreshTokenService {

    private static final Duration REFRESH_TOKEN_EXPIRES_IN = Duration.ofDays(14);
    private final RefreshTokenRepository refreshTokenRepository;

    public RefreshTokenService(RefreshTokenRepository refreshTokenRepository) {
        this.refreshTokenRepository = refreshTokenRepository;
    }

    // トークンを作って保存し、利用者に渡す文字列を返す
    public String issue(Long customerId) {
        String token = RandomToken.generate();
        Instant expiresAt = Instant.now().plus(REFRESH_TOKEN_EXPIRES_IN);

        refreshTokenRepository.save(new RefreshToken(customerId, RandomToken.hash(token), expiresAt));
        return token;
    }

    // 使えるトークンなら、会員の番号を返す
    public Long verify(String token) {
        // 探す：届いたのはそのままの形。DBにあるのはハッシュ
        RefreshToken refreshToken = find(token)
                .orElseThrow(() -> new InvalidRefreshTokenException());

        // 確かめる：使えなければ断る
        if (!refreshToken.isUsable(Instant.now())) {
            throw new InvalidRefreshTokenException();
        }

        return refreshToken.getCustomerId();
    }

    @Transactional
    public void revoke(String token) {
        find(token)
                .ifPresent(refreshToken -> refreshToken.revoke(Instant.now()));
    }

    private Optional<RefreshToken> find(String token) {
        return refreshTokenRepository.findByTokenHash(RandomToken.hash(token));
    }
}
