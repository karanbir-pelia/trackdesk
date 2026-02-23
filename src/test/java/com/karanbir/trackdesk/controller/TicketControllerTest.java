package com.karanbir.trackdesk.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.karanbir.trackdesk.dto.TicketRequest;
import com.karanbir.trackdesk.dto.TicketResponse;
import com.karanbir.trackdesk.exception.GlobalExceptionHandler;
import com.karanbir.trackdesk.exception.ResourceNotFoundException;
import com.karanbir.trackdesk.model.TicketPriority;
import com.karanbir.trackdesk.model.TicketStatus;
import com.karanbir.trackdesk.service.TicketService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(TicketController.class)
@Import(GlobalExceptionHandler.class)
class TicketControllerTest {

        @Autowired
        private MockMvc mockMvc;

        @MockBean
        private TicketService ticketService;

        @Autowired
        private ObjectMapper objectMapper;

        private TicketResponse sampleResponse() {
                return new TicketResponse(1L, "Login issue", "Cannot log in",
                                TicketStatus.OPEN, TicketPriority.HIGH, 1L, "Alice");
        }

    @Test
    void getAllTickets_returns200() throws Exception {
        when(ticketService.getAllTickets()).thenReturn(List.of(sampleResponse()));

        mockMvc.perform(get("/api/tickets"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].title").value("Login issue"));
    }

    @Test
    void getTicketById_notFound_returns404() throws Exception {
        when(ticketService.getTicketById(99L))
                .thenThrow(new ResourceNotFoundException("Ticket not found with id: 99"));

        mockMvc.perform(get("/api/tickets/99"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error").exists());
    }

    @Test
    void getTicketsByCustomer_returns200() throws Exception {
        when(ticketService.getTicketsByCustomerId(1L)).thenReturn(List.of(sampleResponse()));

        mockMvc.perform(get("/api/tickets/customer/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].customerId").value(1));
    }

    @Test
    void getTicketsByStatus_returns200() throws Exception {
        when(ticketService.getTicketsByStatus(TicketStatus.OPEN)).thenReturn(List.of(sampleResponse()));

        mockMvc.perform(get("/api/tickets/status/OPEN"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].status").value("OPEN"));
    }

        @Test
        void createTicket_validInput_returns201() throws Exception {
                TicketRequest req = new TicketRequest();
                req.setTitle("New ticket");
                req.setCustomerId(1L);

                TicketResponse res = new TicketResponse(2L, "New ticket", null,
                                TicketStatus.OPEN, TicketPriority.MEDIUM, 1L, "Alice");
                when(ticketService.createTicket(any())).thenReturn(res);

                mockMvc.perform(post("/api/tickets")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(objectMapper.writeValueAsString(req)))
                                .andExpect(status().isCreated())
                                .andExpect(jsonPath("$.id").value(2));
        }

        @Test
        void createTicket_missingTitle_returns400() throws Exception {
                TicketRequest req = new TicketRequest();
                req.setCustomerId(1L);
                // title intentionally missing

                mockMvc.perform(post("/api/tickets")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(objectMapper.writeValueAsString(req)))
                                .andExpect(status().isBadRequest())
                                .andExpect(jsonPath("$.title").exists());
        }

        @Test
        void updateTicket_toResolved_returns200() throws Exception {
                TicketRequest req = new TicketRequest();
                req.setTitle("Login issue");
                req.setCustomerId(1L);
                req.setStatus(TicketStatus.RESOLVED);
                req.setPriority(TicketPriority.HIGH);

                TicketResponse res = new TicketResponse(1L, "Login issue", "Cannot log in",
                                TicketStatus.RESOLVED, TicketPriority.HIGH, 1L, "Alice");
                when(ticketService.updateTicket(eq(1L), any())).thenReturn(res);

                mockMvc.perform(put("/api/tickets/1")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(objectMapper.writeValueAsString(req)))
                                .andExpect(status().isOk())
                                .andExpect(jsonPath("$.status").value("RESOLVED"));
        }

        @Test
        void deleteTicket_returns204() throws Exception {
                doNothing().when(ticketService).deleteTicket(1L);

                mockMvc.perform(delete("/api/tickets/1"))
                                .andExpect(status().isNoContent());
        }

        @Test
        void deleteTicket_notFound_returns404() throws Exception {
                doThrow(new ResourceNotFoundException("Ticket not found with id: 99"))
                                .when(ticketService).deleteTicket(99L);

                mockMvc.perform(delete("/api/tickets/99"))
                                .andExpect(status().isNotFound());
        }
}
