package fr.formation.progression;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.springframework.stereotype.Service;

@Service
public class ParticipantService {

    static final int CAPACITE_MAX = 20;

    private final Map<Long, Participant> participants = new LinkedHashMap<>();
    private long dernierId = 0;

    public synchronized Participant inscrire(String nom, String email) {
        if (participants.size() >= CAPACITE_MAX) {
            throw new SessionCompleteException();
        }
        long id = ++dernierId;
        Participant participant = new Participant(id, nom, email);
        participants.put(id, participant);
        return participant;
    }

    public synchronized List<Participant> lister() {
        return new ArrayList<>(participants.values());
    }

    public synchronized void retirer(long id) {
        if (participants.remove(id) == null) {
            throw new ParticipantNotFoundException();
        }
    }
}
