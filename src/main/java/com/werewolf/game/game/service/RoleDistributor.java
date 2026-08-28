package com.werewolf.game.game.service;

import com.werewolf.game.common.exception.WerewolfApiException;
import com.werewolf.game.game.model.GamePlayer;
import com.werewolf.game.game.role.Role;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;

import java.security.SecureRandom;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Distributes roles fairly and randomly among joined players according to player count.
 */
@Component
public class RoleDistributor {

    private final SecureRandom random = new SecureRandom();

    public void distributeRoles(List<GamePlayer> players) {
        int count = players.size();
        if (count < 4) {
            throw new WerewolfApiException("Cannot distribute roles: minimum 4 players required", HttpStatus.BAD_REQUEST);
        }

        List<Role> rolePool = new ArrayList<>();

        int werewolfCount;
        if (count <= 5) {
            werewolfCount = 1;
        } else if (count <= 8) {
            werewolfCount = 2;
        } else {
            werewolfCount = 3;
        }

        // Add werewolves
        for (int i = 0; i < werewolfCount; i++) {
            rolePool.add(Role.WEREWOLF);
        }

        // Add 1 Doctor and 1 Detective
        rolePool.add(Role.DOCTOR);
        rolePool.add(Role.DETECTIVE);

        // Fill the rest with Villagers
        int remaining = count - rolePool.size();
        for (int i = 0; i < remaining; i++) {
            rolePool.add(Role.VILLAGER);
        }

        // Shuffle randomly
        Collections.shuffle(rolePool, random);

        // Assign to players
        for (int i = 0; i < count; i++) {
            players.get(i).setRole(rolePool.get(i));
        }
    }
}
