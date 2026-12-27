package ma.ensa.smartcampus.services;

import java.time.LocalTime;
import java.util.*;
import lombok.RequiredArgsConstructor;
import ma.ensa.smartcampus.exception.ApiException;
import ma.ensa.smartcampus.model.AuditLog;
import ma.ensa.smartcampus.repositories.AuditLogRepository;
import ma.ensa.smartcampus.security.CampusPrincipal;
import org.springframework.http.HttpStatus;
import ma.ensa.smartcampus.repositories.CatalogRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class CatalogService {
    private final CatalogRepository catalog;
    private final AuditLogRepository audits;

    public List<Map<String,Object>> list(String key) {
        return catalog.list(key);
    }

    @Transactional
    public void update(CampusPrincipal actor,String key,int id,Map<String,Object> values) {
        if (key.equals("courses") || key.equals("rooms")) throw ApiException.invalid("Utilisez le formulaire dédié.");
        if (values.containsKey("start") && values.containsKey("end") &&
                !LocalTime.parse(values.get("start").toString()).isBefore(LocalTime.parse(values.get("end").toString())))
            throw ApiException.invalid("Horaire invalide.");
        catalog.update(key,id,values);
        audit(actor,"UPDATE",key,id);
    }

    @Transactional
    public void createEquipment(CampusPrincipal actor,String name) {
        if (name == null || name.isBlank()) throw ApiException.invalid("Nom requis.");
        int id = catalog.createEquipment(name.strip());
        audit(actor,"CREATE","equipment",id);
    }

    @Transactional
    public void delete(CampusPrincipal actor,String key,int id) {
        if (!catalog.lock(key,id)) throw ApiException.invalid("Enregistrement introuvable.");
        if (catalog.hasDependencies(key,id))
            throw new ApiException(HttpStatus.CONFLICT,"Suppression impossible. Cet élément est lié à des dossiers existants.");
        catalog.delete(key,id);
        audit(actor,"DELETE",key,id);
    }

    private void audit(CampusPrincipal actor,String action,String key,int id) {
        audits.save(new AuditLog(actor.getId(),action,key,String.valueOf(id),null));
    }
}
