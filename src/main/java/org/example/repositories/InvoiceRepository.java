package org.example.repositories;

import org.example.entities.Invoice;
import org.example.entities.User;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface InvoiceRepository extends JpaRepository<Invoice,Long> {
    List <Invoice> findByClient (User client);
    List <Invoice> findByFreelancer (User freelancer);
    Optional <Invoice> findByInviteCode (String inviteCode);
}
