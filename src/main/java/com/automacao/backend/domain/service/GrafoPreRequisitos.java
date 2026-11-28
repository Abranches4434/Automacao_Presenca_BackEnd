package com.automacao.backend.domain.service;

import java.util.ArrayDeque;
import java.util.Collection;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * RN-PRQ-01: grafo dirigido "disciplina → pré-requisito". Adicionar A → B cria ciclo se A já for alcançável a
 * partir de B (B exige, direta ou indiretamente, A). Busca em profundidade iterativa — sem I/O.
 */
public final class GrafoPreRequisitos {

    private final Map<UUID, Set<UUID>> adjacencia = new HashMap<>();

    public GrafoPreRequisitos(Collection<? extends Aresta> arestas) {
        for (Aresta a : arestas) {
            adjacencia.computeIfAbsent(a.disciplinaId(), k -> new HashSet<>()).add(a.preRequisitoId());
        }
    }

    public boolean criariaCiclo(UUID disciplinaId, UUID novoPreRequisitoId) {
        if (disciplinaId.equals(novoPreRequisitoId)) {
            return true;
        }
        Deque<UUID> pilha = new ArrayDeque<>();
        Set<UUID> visitados = new HashSet<>();
        pilha.push(novoPreRequisitoId);
        while (!pilha.isEmpty()) {
            UUID atual = pilha.pop();
            if (atual.equals(disciplinaId)) {
                return true;
            }
            if (visitados.add(atual)) {
                adjacencia.getOrDefault(atual, Set.of()).forEach(pilha::push);
            }
        }
        return false;
    }

    public record Aresta(UUID disciplinaId, UUID preRequisitoId) { }
}
