package ma.emsi.ambugo.user.repository;

import ma.emsi.ambugo.user.model.Document;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface DocumentRepository extends JpaRepository<Document, Long> {
    List<Document> findByUtilisateurIdOrderByTypeAsc(Long utilisateurId);
}
