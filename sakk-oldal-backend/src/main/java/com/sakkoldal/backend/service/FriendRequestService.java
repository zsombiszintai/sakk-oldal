package com.sakkoldal.backend.service;

import com.sakkoldal.backend.model.dto.PendingRequest;
import com.sakkoldal.backend.model.entity.FriendRequestEntity;
import com.sakkoldal.backend.repository.FriendRequestRepository;
import com.sakkoldal.backend.repository.UserRepository;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Stream;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
@Transactional
@RequiredArgsConstructor
public class FriendRequestService {
    private final UserRepository users;
    private final FriendRequestRepository requests;

    public List<PendingRequest> pending(String subject) {
        var incoming = requests.findByRecipientKeycloakSubAndResolvedFalse(subject);
        var outgoing = requests.findBySenderKeycloakSubAndResolvedFalse(subject);
        return Stream.concat(incoming.stream(), outgoing.stream())
                .sorted(Comparator.comparing(FriendRequestEntity::getId).reversed())
                .map(r -> new PendingRequest(r.getId(), r.getSender().getUsername(), r.getRecipient().getUsername()))
                .toList();
    }

    public void send(String subject, String username) {
        // Lock in ID order so simultaneous requests in opposite directions cannot both succeed.
        var pair = users.findByKeycloakSubOrUsernameOrderById(subject, username);
        var sender = pair.stream().filter(u -> u.getKeycloakSub().equals(subject)).findFirst()
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        var recipient = pair.stream().filter(u -> u.getUsername().equals(username)).findFirst()
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        if (sender == recipient) throw new ResponseStatusException(HttpStatus.BAD_REQUEST);
        if (requests.existsBySenderAndRecipientAndResolvedFalse(sender, recipient)
                || requests.existsBySenderAndRecipientAndResolvedFalse(recipient, sender)
                || sender.getFriends().contains(recipient))
            throw new ResponseStatusException(HttpStatus.CONFLICT);

        var request = new FriendRequestEntity();
        request.setSender(sender);
        request.setRecipient(recipient);
        requests.save(request);
    }

    public void resolve(String subject, long id, boolean accept) {
        var request = requests.findByIdAndRecipientKeycloakSubAndResolvedFalse(id, subject)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        request.setResolved(true);
        if (accept) {
            var sender = request.getSender();
            var recipient = request.getRecipient();
            sender.getFriends().add(recipient);
            recipient.getFriends().add(sender);
        }
    }
}
