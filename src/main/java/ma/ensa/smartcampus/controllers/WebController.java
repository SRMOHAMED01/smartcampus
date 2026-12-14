package ma.ensa.smartcampus.controllers;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class WebController {
    @GetMapping({"/", "/login", "/campus", "/campus/", "/connexion", "/connexion/",
            "/emploi-du-temps", "/emploi-du-temps/", "/absences", "/absences/",
            "/notes", "/notes/", "/salles", "/salles/", "/reservations", "/reservations/",
            "/dashboard/etudiant", "/dashboard/professeur", "/dashboard/admin"})
    public String index() {
        return "forward:/index.html";
    }
}
