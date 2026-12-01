package com.wallet.wallet_service.transfer;

import com.wallet.wallet_service.common.exception.RecipientNotFoundException;
import com.wallet.wallet_service.common.exception.SelfTransferException;
import com.wallet.wallet_service.transfer.dto.RecipientResponse;
import com.wallet.wallet_service.user.User;
import com.wallet.wallet_service.user.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class RecipientService {

    private final UserRepository userRepository;

    @Transactional(readOnly = true)
    public RecipientResponse lookup(Long senderUserId, String email) {
        return RecipientResponse.from(resolveRecipient(senderUserId, email));
    }

    /** Finds a valid recipient for the sender. Reused by TransferService in Step 3.4. */
    public User resolveRecipient(Long senderUserId, String email) {
        String normalizedEmail = email.trim().toLowerCase();

        User recipient = userRepository.findByEmail(normalizedEmail)
                .orElseThrow(() -> new RecipientNotFoundException(normalizedEmail));

        if (recipient.getId().equals(senderUserId)) {
            throw new SelfTransferException();
        }
        return recipient;
    }
}