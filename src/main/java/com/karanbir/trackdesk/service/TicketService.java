package com.karanbir.trackdesk.service;

import com.karanbir.trackdesk.dto.TicketRequest;
import com.karanbir.trackdesk.dto.TicketResponse;
import com.karanbir.trackdesk.model.TicketStatus;
import java.util.List;

public interface TicketService {
    List<TicketResponse> getAllTickets();

    TicketResponse getTicketById(Long id);

    List<TicketResponse> getTicketsByCustomerId(Long customerId);

    List<TicketResponse> getTicketsByStatus(TicketStatus status);

    TicketResponse createTicket(TicketRequest request);

    TicketResponse updateTicket(Long id, TicketRequest request);

    void deleteTicket(Long id);
}
