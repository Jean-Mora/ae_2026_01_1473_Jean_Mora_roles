package com.pucetec.roles.controllers

import com.pucetec.roles.config.SecurityConfig
import com.pucetec.roles.dto.EntryRequest
import com.pucetec.roles.dto.ParkingSpaceResponse
import com.pucetec.roles.dto.TicketResponse
import com.pucetec.roles.services.TicketService
import org.junit.jupiter.api.Test
import org.mockito.Mockito.`when`
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest
import org.springframework.context.annotation.Import
import org.springframework.http.MediaType
import org.springframework.security.core.authority.SimpleGrantedAuthority
import org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt
import org.springframework.test.context.bean.override.mockito.MockitoBean
import org.springframework.test.web.servlet.MockMvc
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post
import org.springframework.test.web.servlet.result.MockMvcResultMatchers.status
import java.time.LocalDateTime

/**
 * Demuestra la autorización por rol: solo USER puede registrar entrada de un vehículo.
 */
@WebMvcTest(TicketController::class)
@Import(SecurityConfig::class)
class TicketControllerSecurityTest {

    @Autowired
    private lateinit var mockMvc: MockMvc

    @MockitoBean
    private lateinit var ticketService: TicketService

    @Test
    fun `POST entry sin token responde 401`() {
        mockMvc.perform(
            post("/tickets/entry")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""{"plate":"PBA-1234","parkingSpaceId":1}""")
        ).andExpect(status().isUnauthorized)
    }

    @Test
    fun `POST entry con rol ADMIN responde 403`() {
        mockMvc.perform(
            post("/tickets/entry")
                .with(jwt().authorities(SimpleGrantedAuthority("ROLE_ADMIN")))
                .contentType(MediaType.APPLICATION_JSON)
                .content("""{"plate":"PBA-1234","parkingSpaceId":1}""")
        ).andExpect(status().isForbidden)
    }

    @Test
    fun `POST entry con rol USER responde 201`() {
        `when`(ticketService.registerEntry(EntryRequest(plate = "PBA-1234", parkingSpaceId = 1L))).thenReturn(
            TicketResponse(
                id = 100L,
                plate = "PBA-1234",
                entryTime = LocalDateTime.now(),
                exitTime = null,
                parkingSpace = ParkingSpaceResponse(id = 1L, code = "A1", occupied = true)
            )
        )

        mockMvc.perform(
            post("/tickets/entry")
                .with(jwt().authorities(SimpleGrantedAuthority("ROLE_USER")))
                .contentType(MediaType.APPLICATION_JSON)
                .content("""{"plate":"PBA-1234","parkingSpaceId":1}""")
        ).andExpect(status().isCreated)
    }
}