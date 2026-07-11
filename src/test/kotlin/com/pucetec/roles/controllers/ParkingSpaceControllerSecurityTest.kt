package com.pucetec.roles.controllers

import com.pucetec.roles.config.SecurityConfig
import com.pucetec.roles.dto.CreateParkingSpaceRequest
import com.pucetec.roles.dto.ParkingSpaceResponse
import com.pucetec.roles.services.ParkingSpaceService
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
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post
import org.springframework.test.web.servlet.result.MockMvcResultMatchers.status

/**
 * Demuestra la autorización por rol: solo ADMIN puede crear espacios.
 * El endpoint de disponibles es público y no exige rol alguno.
 */
@WebMvcTest(ParkingSpaceController::class)
@Import(SecurityConfig::class)
class ParkingSpaceControllerSecurityTest {

    @Autowired
    private lateinit var mockMvc: MockMvc

    @MockitoBean
    private lateinit var parkingSpaceService: ParkingSpaceService

    @Test
    fun `GET disponibles responde 200 sin token`() {
        `when`(parkingSpaceService.getAvailableSpaces()).thenReturn(emptyList())

        mockMvc.perform(get("/parking-spaces/available"))
            .andExpect(status().isOk)
    }

    @Test
    fun `POST espacios sin token responde 401`() {
        mockMvc.perform(
            post("/parking-spaces")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""{"code":"A1"}""")
        ).andExpect(status().isUnauthorized)
    }

    @Test
    fun `POST espacios con rol USER responde 403`() {
        mockMvc.perform(
            post("/parking-spaces")
                .with(jwt().authorities(SimpleGrantedAuthority("ROLE_USER")))
                .contentType(MediaType.APPLICATION_JSON)
                .content("""{"code":"A1"}""")
        ).andExpect(status().isForbidden)
    }

    @Test
    fun `POST espacios con rol ADMIN responde 201`() {
        `when`(parkingSpaceService.createSpace(CreateParkingSpaceRequest(code = "A1"))).thenReturn(
            ParkingSpaceResponse(id = 1L, code = "A1", occupied = false)
        )

        mockMvc.perform(
            post("/parking-spaces")
                .with(jwt().authorities(SimpleGrantedAuthority("ROLE_ADMIN")))
                .contentType(MediaType.APPLICATION_JSON)
                .content("""{"code":"A1"}""")
        ).andExpect(status().isCreated)
    }
}