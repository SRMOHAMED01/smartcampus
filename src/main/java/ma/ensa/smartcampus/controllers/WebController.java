package ma.ensa.smartcampus.controllers;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class WebController {
    @GetMapping("/")
    public String root() {
        return "forward:/index.html";
    }

    @GetMapping({"/login", "/login/", "/connexion", "/connexion/", "/campus", "/campus/",
            "/emploi-du-temps", "/emploi-du-temps/", "/examens", "/examens/",
            "/absences", "/absences/", "/notes", "/notes/",
            "/salles", "/salles/", "/reservations", "/reservations/",
            "/supports", "/supports/", "/profil", "/profil/", "/reservations-salles", "/reservations-salles/",
            "/etudiants", "/etudiants/", "/annonces", "/annonces/", "/reunions", "/reunions/"})
    public String index() {
        return "forward:/index.html";
    }
}
