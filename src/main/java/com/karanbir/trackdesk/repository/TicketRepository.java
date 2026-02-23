package com.karanbir.trackdesk.repository;

import com.karanbir.trackdesk.model.Ticket;
import com.karanbir.trackdesk.model.TicketStatus;
import com.karanbir.trackdesk.model.TicketPriority;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface TicketRepository extends JpaRepository<Ticket, Long> {
    List<Ticket> findByCustomerId(Long customerId);

    List<Ticket> findByStatus(TicketStatus status);

    List<Ticket> findByPriority(TicketPriority priority);

    long countByStatus(TicketStatus status);
}
