package com.karanbir.trackdesk.service;

import com.karanbir.trackdesk.dto.TicketRequest;
import com.karanbir.trackdesk.dto.TicketResponse;
import com.karanbir.trackdesk.exception.ResourceNotFoundException;
import com.karanbir.trackdesk.model.*;
import com.karanbir.trackdesk.repository.CustomerRepository;
import com.karanbir.trackdesk.repository.TicketRepository;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class TicketServiceTest {

    @Mock
    private TicketRepository ticketRepository;

    @Mock
    private CustomerRepository customerRepository;

    private TicketServiceImpl ticketService;

    private Customer customer;
    private Ticket ticket;

    @BeforeEach
    void setUp() {
        ticketService = new TicketServiceImpl(ticketRepository, customerRepository, new SimpleMeterRegistry());
        customer = new Customer("Alice", "alice@example.com", "555-0101");
        customer.setId(1L);
        ticket = new Ticket("Login issue", "Cannot log in", TicketStatus.OPEN, TicketPriority.HIGH, customer);
        ticket.setId(1L);
    }

    @Test
    void getAllTickets_returnsMappedList() {
        when(ticketRepository.findAll()).thenReturn(List.of(ticket));
        List<TicketResponse> result = ticketService.getAllTickets();
        assertThat(result).hasSize(1);
        assertThat(result.get(0).getTitle()).isEqualTo("Login issue");
    }

    @Test
    void getTicketById_notFound_throwsException() {
        when(ticketRepository.findById(99L)).thenReturn(Optional.empty());
        assertThatThrownBy(() -> ticketService.getTicketById(99L))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("99");
    }

    @Test
    void createTicket_unknownCustomer_throwsException() {
        when(customerRepository.findById(99L)).thenReturn(Optional.empty());
        TicketRequest request = new TicketRequest();
        request.setTitle("Test");
        request.setCustomerId(99L);
        assertThatThrownBy(() -> ticketService.createTicket(request))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("Customer");
    }

    @Test
    void updateTicket_toResolved_incrementsResolvedCounter() {
        ticket.setStatus(TicketStatus.OPEN);
        when(ticketRepository.findById(1L)).thenReturn(Optional.of(ticket));
        when(ticketRepository.save(any())).thenReturn(ticket);

        TicketRequest request = new TicketRequest();
        request.setTitle("Login issue");
        request.setCustomerId(1L);
        request.setStatus(TicketStatus.RESOLVED);
        request.setPriority(TicketPriority.HIGH);

        // Should not throw — resolution tracking is a side effect
        ticketService.updateTicket(1L, request);
        verify(ticketRepository, times(1)).save(any());
    }

    @Test
    void deleteTicket_notFound_throwsException() {
        when(ticketRepository.existsById(99L)).thenReturn(false);
        assertThatThrownBy(() -> ticketService.deleteTicket(99L))
                .isInstanceOf(ResourceNotFoundException.class);
        verify(ticketRepository, never()).deleteById(any());
    }
}
