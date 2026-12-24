package RandevuApp.support;

import RandevuApp.domain.auth.service.TokenBlacklistService;

import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

public class InMemoryTokenBlacklistService extends TokenBlacklistService {

    private final Set<String> blacklistedTokenIds = ConcurrentHashMap.newKeySet();

    public InMemoryTokenBlacklistService() {
        super(null);
    }

    @Override
    public void blacklistToken(String tokenId, long expirationMillis) {
        if (tokenId != null) {
            blacklistedTokenIds.add(tokenId);
        }
    }

    @Override
    public boolean isTokenBlacklisted(String token) {
        return token != null && blacklistedTokenIds.contains(token);
    }

    public void clear() {
        blacklistedTokenIds.clear();
    }
}
