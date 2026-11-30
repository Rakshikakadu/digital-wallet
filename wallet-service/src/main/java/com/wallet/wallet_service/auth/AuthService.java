package com.wallet.wallet_service.auth;

import com.wallet.wallet_service.auth.dto.AuthResponse;
import com.wallet.wallet_service.auth.dto.LoginRequest;
import com.wallet.wallet_service.auth.dto.RegisterRequest;
import com.wallet.wallet_service.common.exception.EmailAlreadyExistsException;
import com.wallet.wallet_service.common.exception.InvalidCredentialsException;
import com.wallet.wallet_service.security.JwtService;
import com.wallet.wallet_service.user.User;
import com.wallet.wallet_service.user.UserRepository;
import com.wallet.wallet_service.user.dto.UserResponse;
import com.wallet.wallet_service.wallet.Wallet;
import com.wallet.wallet_service.wallet.WalletRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class AuthService {

    private final UserRepository userRepository;
    private final WalletRepository walletRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;

    @Transactional
    public AuthResponse register(RegisterRequest request) {
        if (userRepository.existsByEmail(request.email())) {
            throw new EmailAlreadyExistsException(request.email());
        }

        User user = createUser(request);
        walletRepository.save(new Wallet(user.getId()));

        return buildAuthResponse(user);
    }

    @Transactional(readOnly = true)
    public AuthResponse login(LoginRequest request) {
        User user = userRepository.findByEmail(request.email())
                .orElseThrow(InvalidCredentialsException::new);

        if (!passwordEncoder.matches(request.password(), user.getPasswordHash())) {
            throw new InvalidCredentialsException();
        }

        return buildAuthResponse(user);
    }

    private User createUser(RegisterRequest request) {
        String passwordHash = passwordEncoder.encode(request.password());
        try {
            return userRepository.save(new User(request.name(), request.email(), passwordHash));
        } catch (DataIntegrityViolationException e) {
            // Two requests with the same email at the same moment: the DB unique constraint catches it
            throw new EmailAlreadyExistsException(request.email());
        }
    }

    private AuthResponse buildAuthResponse(User user) {
        String token = jwtService.generateToken(user.getId(), user.getEmail());
        return AuthResponse.bearer(token, UserResponse.from(user));
    }
}