package ma.ensa.smartcampus.model;

/** The session only stores the fields needed to identify and display the signed-in user. */
public record User(int id, String email, String role, String nom, String prenom, String filiere, String groupe) {
    public String getNomComplet() {
        return nom != null && prenom != null ? prenom + " " + nom : email;
    }

    public boolean isStudent() {
        return "ETUDIANT".equals(role);
    }

    public boolean isTeacher() {
        return "PROFESSEUR".equals(role);
    }

    public boolean isAdmin() {
        return "ADMINISTRATEUR".equals(role);
    }

    public String dashboardPath() {
        if (isStudent()) return "/dashboard/etudiant";
        if (isTeacher()) return "/dashboard/professeur";
        if (isAdmin()) return "/dashboard/admin";
        return "/campus";
    }
}
