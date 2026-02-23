package com.karanbir.trackdesk.service;

import com.karanbir.trackdesk.dto.TicketRequest;
import com.karanbir.trackdesk.dto.TicketResponse;
import com.karanbir.trackdesk.exception.ResourceNotFoundException;
import com.karanbir.trackdesk.model.*;
import com.karanbir.trackdesk.repository.CustomerRepository;
import com.karanbir.trackdesk.repository.TicketRepository;
import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.Timer;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Collectors;

@Service
public class TicketServiceImpl implements TicketService {

    private final TicketRepository ticketRepository;
    private final CustomerRepository customerRepository;

    // Custom metrics
    private final Counter ticketCreatedCounter;
    private final Counter ticketResolvedCounter;
    private final Counter ticketNotFoundCounter;
    private final Timer ticketStatusQueryTimer;

    public TicketServiceImpl(TicketRepository ticketRepository,
            CustomerRepository customerRepository,
            MeterRegistry registry) {
        this.ticketRepository = ticketRepository;
        this.customerRepository = customerRepository;

        // These will appear in Prometheus as:
        // trackdesk_tickets_created_total
        // trackdesk_tickets_resolved_total
        // trackdesk_tickets_not_found_total
        // trackdesk_tickets_status_query_duration_seconds
        this.ticketCreatedCounter = Counter.builder("trackdesk.tickets.created")
                .description("Total tickets created")
                .register(registry);
        this.ticketResolvedCounter = Counter.builder("trackdesk.tickets.resolved")
                .description("Total tickets resolved")
                .register(registry);
        this.ticketNotFoundCounter = Counter.builder("trackdesk.tickets.not_found")
                .description("Total ticket lookup misses")
                .register(registry);
        this.ticketStatusQueryTimer = Timer.builder("trackdesk.tickets.status_query.duration")
                .description("Time taken to query tickets by status")
                .register(registry);
    }

    @Override
    public List<TicketResponse> getAllTickets() {
        return ticketRepository.findAll().stream()
                .map(this::toResponse)
                .collect(Collectors.toList());
    }

    @Override
    public TicketResponse getTicketById(Long id) {
        return ticketRepository.findById(id)
                .map(this::toResponse)
                .orElseGet(() -> {
                    ticketNotFoundCounter.increment();
                    throw new ResourceNotFoundException("Ticket not found with id: " + id);
                });
    }

    @Override
    public List<TicketResponse> getTicketsByCustomerId(Long customerId) {
        if (!customerRepository.existsById(customerId)) {
            throw new ResourceNotFoundException("Customer not found with id: " + customerId);
        }
        return ticketRepository.findByCustomerId(customerId).stream()
                .map(this::toResponse)
                .collect(Collectors.toList());
    }

    @Override
    public List<TicketResponse> getTicketsByStatus(TicketStatus status) {
        return ticketStatusQueryTimer.record(() -> ticketRepository.findByStatus(status).stream()
                .map(this::toResponse)
                .collect(Collectors.toList()));
    }

    @Override
    @Transactional
    public TicketResponse createTicket(TicketRequest request) {
        Customer customer = customerRepository.findById(request.getCustomerId())
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Customer not found with id: " + request.getCustomerId()));
        Ticket ticket = new Ticket(
                request.getTitle(),
                request.getDescription(),
                request.getStatus(),
                request.getPriority(),
                customer);
        TicketResponse response = toResponse(ticketRepository.save(ticket));
        ticketCreatedCounter.increment();
        return response;
    }

    @Override
    @Transactional
    public TicketResponse updateTicket(Long id, TicketRequest request) {
        Ticket ticket = ticketRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Ticket not found with id: " + id));

        boolean wasResolved = ticket.getStatus() != TicketStatus.RESOLVED
                && request.getStatus() == TicketStatus.RESOLVED;

        ticket.setTitle(request.getTitle());
        ticket.setDescription(request.getDescription());
        ticket.setStatus(request.getStatus());
        ticket.setPriority(request.getPriority());

        TicketResponse response = toResponse(ticketRepository.save(ticket));

        // Only count a resolution the first time a ticket moves to RESOLVED
        if (wasResolved) {
            ticketResolvedCounter.increment();
        }
        return response;
    }

    @Override
    @Transactional
    public void deleteTicket(Long id) {
        if (!ticketRepository.existsById(id)) {
            throw new ResourceNotFoundException("Ticket not found with id: " + id);
        }
        ticketRepository.deleteById(id);
    }

    private TicketResponse toResponse(Ticket t) {
        return new TicketResponse(
                t.getId(), t.getTitle(), t.getDescription(),
                t.getStatus(), t.getPriority(),
                t.getCustomer().getId(), t.getCustomer().getName());
    }
}
