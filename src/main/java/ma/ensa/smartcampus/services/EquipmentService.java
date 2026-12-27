package ma.ensa.smartcampus.services;

import ma.ensa.smartcampus.dto.EquipmentResponse;
import java.util.List;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import ma.ensa.smartcampus.exception.ApiException;
import ma.ensa.smartcampus.repositories.EquipmentRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class EquipmentService {
    private final EquipmentRepository inventory;

    public List<EquipmentResponse> types() { return inventory.types(); }
    public Map<Integer,Integer> room(int id) { return inventory.room(id); }
    public Map<Integer,Integer> booking(int id) { return inventory.booking(id); }

    public void validate(int room, Map<Integer,Integer> needs) {
        if (needs == null) throw ApiException.invalid("Équipements invalides.");
        var available = room(room);
        for (var item : needs.entrySet()) {
            if (item.getValue() == null || item.getValue() < 1 || available.getOrDefault(item.getKey(),0) < item.getValue()) {
                throw ApiException.invalid("Équipement indisponible en quantité suffisante.");
            }
        }
    }

    public void record(int booking, Map<Integer,Integer> needs) {
        inventory.record(booking, needs);
    }

    @Transactional
    public void assign(int room, Map<Integer,Integer> quantities) {
        if (!inventory.lock(room)) throw ApiException.invalid("Salle introuvable.");
        if (quantities.values().stream().anyMatch(n -> n == null || n < 1))
            throw ApiException.invalid("Quantité invalide.");
        inventory.replace(room, quantities);
    }
}
