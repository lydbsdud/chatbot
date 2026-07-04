package com.team.chatbot.config

import io.jsonwebtoken.Jwts
import io.jsonwebtoken.security.Keys
import org.springframework.boot.context.properties.EnableConfigurationProperties
import org.springframework.stereotype.Component
import java.util.Base64
import java.util.Date
import java.util.UUID
import javax.crypto.SecretKey

@Component
@EnableConfigurationProperties(JwtProperties::class)
class JwtProvider(private val properties: JwtProperties) {

    private val key: SecretKey = Keys.hmacShaKeyFor(
        Base64.getDecoder().decode(properties.secret)
    )

    fun generateToken(userId: UUID, email: String, role: String): String =
        Jwts.builder()
            .subject(userId.toString())
            .claim("email", email)
            .claim("role", role)
            .issuedAt(Date())
            .expiration(Date(System.currentTimeMillis() + properties.expiration))
            .signWith(key)
            .compact()

    fun validateToken(token: String): Boolean = try {
        Jwts.parser().verifyWith(key).build().parseSignedClaims(token)
        true
    } catch (e: Exception) {
        false
    }

    fun getUserId(token: String): UUID =
        UUID.fromString(
            Jwts.parser().verifyWith(key).build()
                .parseSignedClaims(token).payload.subject
        )

    fun getRole(token: String): String =
        Jwts.parser().verifyWith(key).build()
            .parseSignedClaims(token).payload["role"] as String
}
