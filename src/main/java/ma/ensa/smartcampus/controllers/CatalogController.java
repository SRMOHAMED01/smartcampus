package ma.ensa.smartcampus.controllers;

import java.util.*;
import lombok.RequiredArgsConstructor;
import ma.ensa.smartcampus.dto.Message;
import ma.ensa.smartcampus.security.CampusPrincipal;
import ma.ensa.smartcampus.services.CatalogService;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/admin")
@RequiredArgsConstructor
public class CatalogController {
    private final CatalogService catalog;
    @GetMapping("/catalog/{key}")
    public List<Map<String,Object>> list(@PathVariable String key) { return catalog.list(key); }
    @PutMapping("/catalog/{key}/{id}")
    public Message update(@AuthenticationPrincipal CampusPrincipal actor,@PathVariable String key,@PathVariable int id,
                          @RequestBody Map<String,Object> values) {
        catalog.update(actor,key,id,values);
        return new Message("Modification enregistrée.");
    }
    @DeleteMapping("/catalog/{key}/{id}")
    public Message delete(@AuthenticationPrincipal CampusPrincipal actor,@PathVariable String key,@PathVariable int id) {
        catalog.delete(actor,key,id);
        return new Message("Suppression enregistrée.");
    }
    public record EquipmentRequest(String name) {}

    @PostMapping("/equipment")
    public Message equipment(@AuthenticationPrincipal CampusPrincipal actor,@RequestBody EquipmentRequest values) {
        catalog.createEquipment(actor,values.name());
        return new Message("Équipement créé.");
    }
}
