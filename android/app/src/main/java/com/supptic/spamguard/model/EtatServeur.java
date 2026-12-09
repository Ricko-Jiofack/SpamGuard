package com.supptic.spamguard.model;

/**
 * Réponse de GET /api/sante : {"statut":"ok"}
 * Le nom du champ Java doit correspondre à la clé JSON.
 */
public class EtatServeur {

    private String statut;

    public String getStatut() {
        return statut;
    }
}
