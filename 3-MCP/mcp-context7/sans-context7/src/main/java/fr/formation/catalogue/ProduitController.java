package fr.formation.catalogue;

import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

@RestController
public class ProduitController {

    private static final Map<Long, Produit> PRODUITS = Map.of(
            1L, new Produit(1, "Clavier mécanique"),
            2L, new Produit(2, "Souris sans fil"),
            3L, new Produit(3, "Écran 27 pouces"));

    @GetMapping("/produits/{id}")
    public Produit produit(@PathVariable long id) {
        Produit produit = PRODUITS.get(id);
        if (produit == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Produit " + id + " introuvable");
        }
        return produit;
    }
}
