package com.showstopper.api.discord;

import com.showstopper.api.domain.model.*;
import com.showstopper.api.domain.repository.MatchRepository;
import com.showstopper.api.domain.repository.TeamMemberRepository;
import com.showstopper.api.domain.repository.TournamentRepository;
import com.showstopper.api.domain.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Consultas de negocio usadas por comandos del bot (slash y prefijo).
 */
@Service
@RequiredArgsConstructor
public class DiscordCommandService {

    private final UserRepository userRepository;
    private final TeamMemberRepository teamMemberRepository;
    private final TournamentRepository tournamentRepository;
    private final MatchRepository matchRepository;

    public Optional<User> findLinkedUser(String discordId) {
        return userRepository.findByDiscordId(discordId);
    }

    public void unlinkDiscord(String discordId) {
        userRepository.findByDiscordId(discordId).ifPresent(user -> {
            user.setDiscordId(null);
            userRepository.save(user);
        });
    }

    public Optional<TeamMember> findMembership(User user) {
        return teamMemberRepository.findByUser(user);
    }

    public List<TeamMember> listTeamMembers(Integer teamId) {
        return teamMemberRepository.findByTeamId(teamId);
    }

    public List<UpcomingMatchView> findUpcomingMatches(Integer teamId) {
        List<UpcomingMatchView> upcoming = new ArrayList<>();
        for (Tournament t : tournamentRepository.findByStatus(TournamentStatus.ONGOING)) {
            for (Match m : matchRepository.findByTournamentIdOrderByRoundAscPositionAsc(t.getId())) {
                if (m.getStatus() != MatchStatus.PENDING) {
                    continue;
                }
                boolean involved = (m.getTeamA() != null && teamId.equals(m.getTeamA().getId()))
                        || (m.getTeamB() != null && teamId.equals(m.getTeamB().getId()));
                if (!involved) {
                    continue;
                }
                String rival;
                if (m.getTeamA() != null && teamId.equals(m.getTeamA().getId())) {
                    rival = m.getTeamB() != null ? m.getTeamB().getName() : "Pendiente";
                } else {
                    rival = m.getTeamA() != null ? m.getTeamA().getName() : "Pendiente";
                }
                upcoming.add(new UpcomingMatchView(
                        t.getId(),
                        t.getName(),
                        m.getId(),
                        m.getRound(),
                        rival
                ));
            }
        }
        return upcoming;
    }

    public record UpcomingMatchView(
            Integer tournamentId,
            String tournamentName,
            Integer matchId,
            Integer round,
            String rival
    ) {}
}
