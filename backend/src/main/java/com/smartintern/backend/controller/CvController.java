package com.smartintern.backend.controller;

import com.smartintern.backend.entity.User;
import com.smartintern.backend.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.*;

@RestController
@RequestMapping("/api/etudiant")
@RequiredArgsConstructor
@CrossOrigin(origins = "*")
public class CvController {

    private final UserRepository userRepository;
    private static final String UPLOAD_DIR = "uploads/cv/";

    @PostMapping("/cv")
    public ResponseEntity<?> uploadCv(
            @RequestParam("file") MultipartFile file,
            Authentication authentication) throws IOException {

        String email = authentication.getName();
        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new RuntimeException("Utilisateur non trouvé"));

        // Vérification type fichier
        String contentType = file.getContentType();
        if (contentType == null || !contentType.equals("application/pdf")) {
            return ResponseEntity.badRequest().body("Seuls les fichiers PDF sont acceptés");
        }

        // Vérification taille (5MB max)
        if (file.getSize() > 5 * 1024 * 1024) {
            return ResponseEntity.badRequest().body("Le fichier ne doit pas dépasser 5MB");
        }

        // Création du dossier si inexistant
        Path uploadPath = Paths.get(UPLOAD_DIR);
        if (!Files.exists(uploadPath)) {
            Files.createDirectories(uploadPath);
        }

        // Sauvegarde avec nom unique
        String filename = "cv_" + user.getId() + "_" + System.currentTimeMillis() + ".pdf";
        Path filePath = uploadPath.resolve(filename);
        Files.copy(file.getInputStream(), filePath, StandardCopyOption.REPLACE_EXISTING);

        // Mise à jour du chemin CV dans le profil utilisateur
        user.setCvPath(filename);
        userRepository.save(user);

        return ResponseEntity.ok().body(java.util.Map.of(
                "message", "CV téléversé avec succès",
                "filename", filename
        ));
    }

    @GetMapping("/cv")
    public ResponseEntity<?> getCvInfo(Authentication authentication) {
        String email = authentication.getName();
        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new RuntimeException("Utilisateur non trouvé"));

        if (user.getCvPath() == null) {
            return ResponseEntity.ok().body(java.util.Map.of("hasCv", false));
        }
        return ResponseEntity.ok().body(java.util.Map.of(
                "hasCv", true,
                "filename", user.getCvPath()
        ));
    }
}