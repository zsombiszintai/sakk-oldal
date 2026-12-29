package com.sakkoldal.backend.model.entity;

import jakarta.persistence.*;

@Entity
@Table(name = "lobby_lock")
public class LobbyLock {
    @Id private Integer id;
}
