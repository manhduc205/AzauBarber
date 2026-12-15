package com.manhduc205.azaubarber;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.manhduc205.azaubarber.models.dtos.request.*;
import com.manhduc205.azaubarber.models.entities.Booking;
import com.manhduc205.azaubarber.models.enums.BookingStatus;
import com.manhduc205.azaubarber.models.enums.Period;
import com.manhduc205.azaubarber.repositories.BookingRepository;
import com.manhduc205.azaubarber.services.*;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import java.time.*;
import java.util.List;
import java.util.concurrent.*;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class BookingTests {
    @Autowired MockMvc mvc;
    @Autowired Clock clock;
    @Autowired ObjectMapper mapper;
    @Autowired BookingRepository repository;
    @Autowired BookingService bookings;
    @Autowired ShopService shop;

    private LocalDate tomorrow;
    private static final String PHONE = "0900000001";
    private static final String SECOND = "0900000002";
    private static final String THIRD = "0900000003";

    @BeforeEach
    void reset() {
        repository.deleteAll();
        tomorrow = LocalDate.now(clock).plusDays(1);
    }

    private MockHttpServletRequestBuilder book(String phone, String key, String time, int people) throws Exception {
        var body = new BookingRequest(phone, people, tomorrow, time, List.of("gray-cover"), null);
        return post("/api/v1/bookings").header("Idempotency-Key", key)
                .contentType("application/json").content(mapper.writeValueAsBytes(body));
    }

    @Test
    void idempotentAndLimitedEvenWhenForwardedHeadersChange() throws Exception {
        mvc.perform(book(PHONE, "a", "08:00", 1)).andExpect(status().isCreated());
        mvc.perform(book(PHONE, "a", "08:00", 1)).andExpect(status().isCreated());
        assertThat(repository.count()).isOne();
        mvc.perform(book(SECOND, "a", "09:00", 1)).andExpect(status().isConflict());
        mvc.perform(book(SECOND, "b", "09:00", 1)).andExpect(status().isCreated());
        mvc.perform(book(THIRD, "c", "10:00", 1).header("X-Real-IP", "10.0.0.9")
                .header("X-Forwarded-For", "10.0.0.9")).andExpect(status().isTooManyRequests());
        mvc.perform(book(PHONE, "d", "10:00", 1)).andExpect(status().isCreated());
        mvc.perform(book(PHONE, "e", "11:00", 1)).andExpect(status().isTooManyRequests());
        mvc.perform(book(THIRD, "f", "11:00", 1).with(req -> {
            req.setRemoteAddr("10.0.0.9");
            return req;
        })).andExpect(status().isCreated());
    }

    @Test
    void preventsOverlappingGroupsAndRejectsInvalidTimes() throws Exception {
        mvc.perform(book(PHONE, "a", "08:00", 2)).andExpect(status().isCreated())
                .andExpect(jsonPath("$.endTime").value("08:40")).andExpect(jsonPath("$.total").value(120000));
        mvc.perform(book(SECOND, "b", "08:20", 2)).andExpect(status().isConflict());
        mvc.perform(book(SECOND, "c", "08:20", 1)).andExpect(status().isConflict());
        mvc.perform(book(THIRD, "x", "08:05", 1).with(req -> {
            req.setRemoteAddr("10.0.0.10");
            return req;
        })).andExpect(status().isConflict());
        mvc.perform(book(SECOND, "d", "19:40", 1)).andExpect(status().isConflict());
        mvc.perform(book(SECOND, "e", "08:60", 1)).andExpect(status().isBadRequest());
        mvc.perform(book(SECOND, "f", "12:00", 0)).andExpect(status().isBadRequest());
        mvc.perform(get("/api/v1/slots").param("date", tomorrow.plusDays(6).toString())
                .param("serviceIds", "cut-basic")).andExpect(status().isBadRequest());
    }

    @Test
    void expiredLimitAndCompletedRevenueUseAppointmentDate() throws Exception {
        mvc.perform(book(PHONE, "first", "08:00", 3)).andExpect(status().isCreated());
        var old = repository.findByRequestKey("first").orElseThrow();
        old.setCreatedAt(clock.instant().minus(Duration.ofDays(1)));
        old.setAppointmentDate(LocalDate.now(clock).minusDays(1));
        repository.save(old);
        bookings.changeStatus(old.getId(), BookingStatus.COMPLETED, 145000L);
        var stats = bookings.statistics(old.getAppointmentDate(), Period.WEEK);
        assertThat(stats.revenue()).isEqualTo(145000);
        assertThat(stats.completed()).isOne();
        assertThat(stats.projectedRevenue()).isEqualTo(145000);
        assertThat(stats.series().stream().mapToInt(p -> p.completedGuests()).sum()).isEqualTo(3);
        mvc.perform(book(SECOND, "second", "09:00", 1)).andExpect(status().isCreated());
        mvc.perform(book(THIRD, "third", "09:40", 1)).andExpect(status().isCreated());
    }

    @Test
    void laterServiceEditsDoNotChangeBookedPriceOrDuration() throws Exception {
        mvc.perform(book(PHONE, "first", "08:00", 3)).andExpect(status().isCreated());
        var original = shop.services(false).stream().filter(s -> s.id().equals("gray-cover")).findFirst().orElseThrow();
        try {
            shop.saveService(original.id(), new ServiceRequest("Gội", "", 50000L, null, null, 10, 1, true));
            var ticket = bookings.lookup(PHONE, "test").getFirst();
            assertThat(ticket.total()).isEqualTo(original.price());
            assertThat(ticket.services().getFirst()).isEqualTo(original);
            assertThat(bookings.slots(tomorrow, List.of(original.id()), 1).get(1).available()).isFalse();
        } finally {
            shop.saveService(original.id(), new ServiceRequest(original.name(), original.description(),
                    original.price(), original.maxPrice(), original.childPrice(), original.durationMinutes(), original.sortOrder(), true));
        }
    }

    @Test
    void onlyOneConcurrentSingleBookingWins() throws Exception {
        try (var pool = Executors.newFixedThreadPool(2)) {
            var start = new CountDownLatch(1);
            Callable<Integer> first = () -> {
                start.await();
                return mvc.perform(book(PHONE, "a", "09:00", 1)).andReturn().getResponse().getStatus();
            };
            Callable<Integer> second = () -> {
                start.await();
                return mvc.perform(book(SECOND, "b", "09:00", 1)).andReturn().getResponse().getStatus();
            };
            var a = pool.submit(first);
            var b = pool.submit(second);
            start.countDown();
            assertThat(List.of(a.get(10, TimeUnit.SECONDS), b.get(10, TimeUnit.SECONDS)))
                    .containsExactlyInAnyOrder(201, 409);
            assertThat(repository.count()).isOne();
            assertThat(bookings.slots(tomorrow, List.of("cut-basic"), 1).get(3).available()).isFalse();
        }
    }

    @Test
    void warningsPersistAfterRejectionAndOnlyAdminCanBlock() throws Exception {
        String admin = token("admin/login", new LoginRequest("0378808430", "admin123"));
        String phone = "0900000099";
        String bans = "/api/v1/admin/bans";
        var body = mapper.writeValueAsBytes(new BanRequest(phone, "Đặt lặp"));
        mvc.perform(post(bans).contentType("application/json").content(body)).andExpect(status().isUnauthorized());
        mvc.perform(book(phone, "a", "08:00", 1)).andExpect(status().isCreated());
        mvc.perform(book(phone, "b", "09:00", 1)).andExpect(status().isCreated());
        mvc.perform(book(phone, "c", "10:00", 1)).andExpect(status().isTooManyRequests());
        mvc.perform(get("/api/v1/admin/audit").param("warnings", "true").param("phone", phone)
                        .header("Authorization", admin)).andExpect(status().isOk())
                .andExpect(jsonPath("$.entries[0].action").value("LIMITED"))
                .andExpect(jsonPath("$.entries[0].phoneAttempts").value(3));
        mvc.perform(post(bans).header("Authorization", admin).contentType("application/json").content(body))
                .andExpect(status().isNoContent());
        mvc.perform(book(phone, "d", "11:00", 1)).andExpect(status().isForbidden());
        mvc.perform(get(bans).header("Authorization", admin)).andExpect(jsonPath("$[0].phone").value(phone));
        mvc.perform(delete(bans + "/" + phone).header("Authorization", admin)).andExpect(status().isNoContent());
        mvc.perform(book(phone, "d", "11:00", 1)).andExpect(status().isTooManyRequests());
        assertThat(repository.count()).isEqualTo(2);
    }

    private String token(String url, Object body) throws Exception {
        var result = mvc.perform(post("/api/v1/" + url).contentType("application/json")
                .content(mapper.writeValueAsBytes(body))).andExpect(status().isOk()).andReturn();
        return "Bearer " + mapper.readTree(result.getResponse().getContentAsByteArray()).get("accessToken").asText();
    }

    @Test
    void lookupIsReadOnlyWithoutOriginalBookingKey() throws Exception {
        mvc.perform(book(PHONE, "a", "08:00", 1)).andExpect(status().isCreated());
        mvc.perform(book(SECOND, "b", "09:00", 1)).andExpect(status().isCreated());
        mvc.perform(post("/api/v1/bookings/lookup").contentType("application/json")
                        .content("{\"phone\":\"0900 000 001\"}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].time").value("08:00"))
                .andExpect(jsonPath("$[0].requestKey").doesNotExist())
                .andExpect(jsonPath("$[0].phone").doesNotExist());
        String path = "/api/v1/bookings/" + bookings.lookup(PHONE, "test").getFirst().id();
        mvc.perform(delete(path).header("Idempotency-Key", "b")).andExpect(status().isNotFound());
        mvc.perform(delete(path).header("Idempotency-Key", "a")).andExpect(status().isNoContent());
        assertThat(bookings.lookup(PHONE, "test").getFirst().status()).isEqualTo(BookingStatus.CANCELLED);
    }

    @Test
    void customerNameIsPrivateAndPartOfIdempotency() throws Exception {
        var body = new BookingRequest(PHONE, 1, tomorrow, "08:00", List.of("gray-cover"), "  Tuấn Anh  ");
        mvc.perform(book(PHONE, "name", "08:00", 1).content(mapper.writeValueAsBytes(body)))
                .andExpect(status().isCreated());
        assertThat(bookings.appointments(tomorrow).getFirst().customerName()).isEqualTo("Tuấn Anh");
        assertThat(bookings.lookup(PHONE, "test").getFirst().customerName()).isNull();
        mvc.perform(book(PHONE, "name", "08:00", 1)).andExpect(status().isConflict());
        mvc.perform(book(PHONE, "long", "08:00", 1)
                .content(mapper.writeValueAsString(body).replace("Tuấn Anh", "a".repeat(61))))
                .andExpect(status().isBadRequest());
    }

    @Test
    @org.springframework.transaction.annotation.Transactional
    void stylesKeepTheirCoverAndExtraPhotos() throws Exception {
        String admin = token("admin/login", new LoginRequest("0378808430", "admin123"));
        var config = mapper.valueToTree(shop.settings());
        var style = (com.fasterxml.jackson.databind.node.ObjectNode) config.path("settings").path("styles").get(0);
        var extra = style.putArray("extraImages");
        extra.add(style.get("image").asText());
        style.put("image", "/images/new-cover.webp");
        var url = "/api/v1/admin/shop";
        mvc.perform(put(url).header("Authorization", admin).contentType("application/json")
                        .content(mapper.writeValueAsBytes(config))).andExpect(status().isOk());
        var updated = shop.settings();
        assertThat(updated.settings().styles().getFirst().extraImages()).hasSize(1);
        assertThat(updated.settings().styles().getFirst().image()).isEqualTo("/images/new-cover.webp");
        extra.add("https://example.org/invalid.jpg");
        mvc.perform(put(url).header("Authorization", admin).contentType("application/json")
                        .content(mapper.writeValueAsBytes(config))).andExpect(status().isBadRequest());
    }

    @Test
    @org.springframework.transaction.annotation.Transactional
    void workAlbumsValidateCoversAndExtraImages() throws Exception {
        String admin = token("admin/login", new LoginRequest("0378808430", "admin123"));
        var config = mapper.valueToTree(shop.settings());
        var settings = (com.fasterxml.jackson.databind.node.ObjectNode) config.path("settings");
        String cover = settings.path("work").get(0).asText();
        var extras = settings.putObject("workExtras").putArray(cover);
        extras.add(cover);
        String url = "/api/v1/admin/shop";
        mvc.perform(put(url).header("Authorization", admin).contentType("application/json")
                .content(mapper.writeValueAsBytes(config))).andExpect(status().isBadRequest());
        extras.removeAll().add("/images/sport.webp");
        mvc.perform(put(url).header("Authorization", admin).contentType("application/json")
                .content(mapper.writeValueAsBytes(config))).andExpect(status().isOk());
        assertThat(shop.settings().settings().workExtras().get(cover)).containsExactly("/images/sport.webp");
    }

    @Test
    void deviceCanResumeOncePerChallengeUntilLogout() throws Exception {
        var key = java.security.KeyPairGenerator.getInstance("EC");
        key.initialize(new java.security.spec.ECGenParameterSpec("secp256r1"));
        var pair = key.generateKeyPair();
        var encoder = java.util.Base64.getEncoder();
        var login = new LoginRequest("0378808430", "admin123", encoder.encodeToString(pair.getPublic().getEncoded()));
        var response = mvc.perform(post("/api/v1/admin/login").contentType("application/json")
                .content(mapper.writeValueAsBytes(login))).andExpect(status().isOk()).andReturn().getResponse();
        var data = mapper.readTree(response.getContentAsByteArray());
        var id = java.util.UUID.fromString(data.get("rememberedId").asText());
        String path = "/api/v1/admin/session/";
        var invalid = mvc.perform(post(path + "challenge")).andReturn().getResponse();
        var wrongProof = new RestoreRequest(id, mapper.readTree(invalid.getContentAsByteArray()).get("challenge").asText(),
                encoder.encodeToString(new byte[64]));
        mvc.perform(post(path + "restore").contentType("application/json")
                .content(mapper.writeValueAsBytes(wrongProof))).andExpect(status().isUnauthorized());
        var challenge = mvc.perform(post(path + "challenge")).andExpect(status().isOk()).andReturn().getResponse();
        var value = mapper.readTree(challenge.getContentAsByteArray()).get("challenge").asText();
        var signer = java.security.Signature.getInstance("SHA256withECDSAinP1363Format");
        signer.initSign(pair.getPrivate());
        signer.update(value.getBytes(java.nio.charset.StandardCharsets.UTF_8));
        var proof = new RestoreRequest(id, value, encoder.encodeToString(signer.sign()));
        String resumed = token("admin/session/restore", proof);
        mvc.perform(post(path + "restore").contentType("application/json")
                .content(mapper.writeValueAsBytes(proof))).andExpect(status().isUnauthorized());
        mvc.perform(post("/api/v1/auth/logout").header("Authorization", resumed)).andExpect(status().isNoContent());
        mvc.perform(get("/api/v1/admin/shop").header("Authorization", "Bearer " + data.get("accessToken").asText()))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void childPriceComesFromMenu() throws Exception {
        var body = new BookingRequest(PHONE, 1, tomorrow, "08:00", List.of("cut-basic:child"), null);
        mvc.perform(post("/api/v1/bookings").header("Idempotency-Key", "child")
                        .contentType("application/json").content(mapper.writeValueAsBytes(body)))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.total").value(40000));
    }

    @Test
    @org.springframework.transaction.annotation.Transactional
    void passwordChangeRevokesOldSessions() throws Exception {
        var original = new LoginRequest("0378 808 430", "admin123");
        String admin = token("admin/login", original);
        mvc.perform(put("/api/v1/admin/password").header("Authorization", admin)
                .contentType("application/json")
                .content(mapper.writeValueAsBytes(new ChangePasswordRequest("wrong", "new-secret"))))
                .andExpect(status().isBadRequest());
        mvc.perform(put("/api/v1/admin/password").header("Authorization", admin)
                .contentType("application/json")
                .content(mapper.writeValueAsBytes(new ChangePasswordRequest("admin123", "new-secret"))))
                .andExpect(status().isNoContent());
        mvc.perform(get("/api/v1/admin/shop").header("Authorization", admin)).andExpect(status().isUnauthorized());
        mvc.perform(post("/api/v1/admin/login").contentType("application/json")
                .content(mapper.writeValueAsBytes(original))).andExpect(status().isUnauthorized());
        token("admin/login", new LoginRequest("0378808430", "new-secret"));
    }

    private Booking visit(String phone, String name, int daysAgo, BookingStatus status) {
        return Booking.builder().phone(phone).customerName(name).status(status).partySize(3)
                .requestKey(java.util.UUID.randomUUID().toString()).createdAt(clock.instant().minus(Duration.ofDays(daysAgo))).ipHash("test")
                .appointmentDate(LocalDate.now(clock).minusDays(daysAgo)).startTime(LocalTime.of(8, 0))
                .endTime(LocalTime.of(8, 20)).services(List.of()).total(50000).build();
    }

    @Test
    void customerRankingCountsOnlyCompletedAppointmentsAndStarsArePrivate() throws Exception {
        repository.saveAll(List.of(
                visit(PHONE, "Tên cũ", 400, BookingStatus.COMPLETED),
                visit(PHONE, "Anh Minh", 30, BookingStatus.COMPLETED),
                visit(PHONE, null, 5, BookingStatus.COMPLETED),
                visit(PHONE, "Tên khác", 3, BookingStatus.CANCELLED),
                visit(SECOND, "An", 1, BookingStatus.COMPLETED),
                visit(THIRD, null, 2, BookingStatus.CONFIRMED)));
        String path = "/api/v1/admin/customers";
        String mark = path + "/regular?value=true";
        String body = mapper.writeValueAsString(new PhoneRequest(PHONE));
        mvc.perform(get(path)).andExpect(status().isUnauthorized());
        mvc.perform(put(mark).contentType("application/json").content(body)).andExpect(status().isUnauthorized());
        String admin = token("admin/login", new LoginRequest("0378808430", "admin123"));
        mvc.perform(put(mark).header("Authorization", admin).contentType("application/json")
                .content(mapper.writeValueAsBytes(new PhoneRequest(THIRD)))).andExpect(status().isBadRequest());
        mvc.perform(get(path).header("Authorization", admin)).andExpect(status().isOk())
                .andExpect(jsonPath("$.total").value(2))
                .andExpect(jsonPath("$.entries[0].customerName").value("Anh Minh"))
                .andExpect(jsonPath("$.entries[0].completed").value(3))
                .andExpect(jsonPath("$.entries[0].regular").value(false))
                .andExpect(jsonPath("$.entries[1].phone").value(SECOND))
                .andExpect(jsonPath("$.entries[1].completed").value(1));
        for (int i = 0; i < 2; i++) {
            mvc.perform(put(mark).header("Authorization", admin).contentType("application/json").content(body))
                    .andExpect(status().isNoContent());
        }
        mvc.perform(get(path).param("regularOnly", "true").header("Authorization", admin))
                .andExpect(jsonPath("$.total").value(1)).andExpect(jsonPath("$.entries[0].regular").value(true));
        mvc.perform(book(PHONE, "return", "09:00", 1)).andExpect(status().isCreated())
                .andExpect(jsonPath("$.regular").doesNotExist());
        assertThat(bookings.appointments(tomorrow).getFirst().regular()).isTrue();
        assertThat(bookings.lookup(PHONE, "test")).allMatch(b -> b.regular() == null);
        assertThat(bookings.customers(PHONE, false, 0).entries().getFirst().completed()).isEqualTo(3);
        mvc.perform(put(path + "/regular?value=false").header("Authorization", admin)
                .contentType("application/json").content(body)).andExpect(status().isNoContent());
        assertThat(bookings.appointments(tomorrow).getFirst().regular()).isFalse();
        assertThat(bookings.customers("", true, 0).entries()).isEmpty();
    }

    @Test
    void customerRankingPaginatesAfterGroupingAndKeepsTiesStable() {
        for (int i = 0; i < 21; i++) {
            repository.save(visit("09000000%02d".formatted(i), null, 2, BookingStatus.COMPLETED));
        }
        var first = bookings.customers("", false, 0);
        assertThat(first.pages()).isEqualTo(2);
        assertThat(first.total()).isEqualTo(21);
        assertThat(first.entries()).hasSize(20);
        assertThat(bookings.customers("", false, 1).entries().getFirst().phone()).isEqualTo("0900000020");
        assertThat(bookings.customers("0020", false, 0).total()).isOne();
    }

    @Test
    void statisticsRespectWeekMonthAndYearBoundaries() throws Exception {
        var dates = List.of("2026-12-28", "2027-01-03", "2027-01-04");
        for (int i = 0; i < dates.size(); i++) {
            var key = dates.get(i);
            mvc.perform(book(i == 2 ? SECOND : PHONE, key, LocalTime.of(8 + i, 0).toString(), 1))
                    .andExpect(status().isCreated());
            var booking = repository.findByRequestKey(key).orElseThrow();
            booking.setAppointmentDate(LocalDate.parse(key));
            repository.save(booking);
        }
        var sunday = LocalDate.of(2027, 1, 3);
        var week = bookings.statistics(sunday, Period.WEEK);
        assertThat(week.bookings()).isEqualTo(2);
        assertThat(week.customers()).isOne();
        assertThat(week.series()).extracting(p -> p.label())
                .containsExactly("28/12", "29/12", "30/12", "31/12", "01/01", "02/01", "03/01");
        assertThat(week.series()).extracting(p -> p.bookings()).containsExactly(1, 0, 0, 0, 0, 0, 1);
        var month = bookings.statistics(sunday, Period.MONTH);
        assertThat(month.bookings()).isEqualTo(2);
        assertThat(month.series()).extracting(p -> p.bookings()).containsExactly(1, 1, 0, 0, 0);
        assertThat(month.series().getFirst().label()).isEqualTo("01/01 – 03/01");
        assertThat(bookings.statistics(LocalDate.of(2027, 5, 1), Period.MONTH).series()).hasSize(6);
        var year = bookings.statistics(sunday, Period.YEAR);
        assertThat(year.series()).hasSize(12);
        assertThat(year.series().getFirst().bookings()).isEqualTo(2);
    }

    @Autowired com.manhduc205.azaubarber.repositories.DeviceTokenRepository devices;

    @Test
    void ownerNotificationsAndDeviceLifecycle() throws Exception {
        String path = "/api/v1/admin/notifications";
        mvc.perform(get(path)).andExpect(status().isUnauthorized());
        String admin = token("admin/login", new LoginRequest("0378808430", "admin123"));
        var id = java.util.UUID.randomUUID();
        var device = new DeviceRequest(id, "fake-browser-token", "WEB");
        for (int i = 0; i < 2; i++) {
            mvc.perform(put("/api/v1/admin/devices").header("Authorization", admin)
                    .contentType("application/json").content(mapper.writeValueAsBytes(device)))
                    .andExpect(status().isNoContent());
            mvc.perform(book(PHONE, "new", "08:00", 2)).andExpect(status().isCreated());
        }
        mvc.perform(book(SECOND, "conflict", "08:00", 1)).andExpect(status().isConflict());
        assertThat(devices.findByUserIdAndActiveTrue("0378808430")).hasSize(1);
        var json = mvc.perform(get(path).header("Authorization", admin))
                .andExpect(jsonPath("$.unreadCount").value(1))
                .andExpect(jsonPath("$.items.length()").value(1))
                .andExpect(jsonPath("$.items[0].read").value(false))
                .andReturn().getResponse().getContentAsString();
        var item = mapper.readTree(json).path("items").get(0);
        var url = path + "/" + item.path("id").asLong();
        mvc.perform(get(url + "/booking")).andExpect(status().isUnauthorized());
        mvc.perform(get(url + "/booking").header("Authorization", admin))
                .andExpect(jsonPath("$.phone").value(PHONE))
                .andExpect(jsonPath("$.id").value(item.path("bookingId").asText()));
        mvc.perform(patch(url + "/read").header("Authorization", admin)).andExpect(status().isNoContent());
        mvc.perform(get(path).header("Authorization", admin)).andExpect(jsonPath("$.unreadCount").value(0))
                .andExpect(jsonPath("$.items[0].readAt").isNotEmpty());
        mvc.perform(book(SECOND, "next", "10:00", 1)).andExpect(status().isCreated());
        mvc.perform(patch(path + "/read-all").header("Authorization", admin)).andExpect(status().isNoContent());
        mvc.perform(get(path).header("Authorization", admin)).andExpect(jsonPath("$.unreadCount").value(0));
        mvc.perform(post("/api/v1/auth/logout").param("deviceId", id.toString())
                .header("Authorization", admin)).andExpect(status().isNoContent());
        assertThat(devices.findByUserIdAndActiveTrue("0378808430")).isEmpty();
    }

    @Test
    void adminSettingsAndStats() throws Exception {
        String admin = token("admin/login", new LoginRequest("0378808430", "admin123"));
        mvc.perform(book(PHONE, "a", "08:00", 2)).andExpect(status().isCreated());
        mvc.perform(book(PHONE, "b", "09:00", 3)).andExpect(status().isCreated());
        bookings.cancel(bookings.lookup(PHONE, "test").getFirst().id(), "b");
        for (String period : List.of("WEEK", "MONTH", "YEAR")) {
            mvc.perform(get("/api/v1/admin/statistics").header("Authorization", admin)
                            .param("date", tomorrow.toString()).param("period", period))
                    .andExpect(status().isOk()).andExpect(jsonPath("$.bookings").value(2))
                    .andExpect(jsonPath("$.customers").value(1)).andExpect(jsonPath("$.guests").value(2))
                    .andExpect(jsonPath("$.cancelled").value(1)).andExpect(jsonPath("$.revenue").value(0));
        }
        mvc.perform(get("/api/v1/admin/statistics").header("Authorization", admin)
                        .param("date", tomorrow.toString()))
                .andExpect(jsonPath("$.series.length()").value(7))
                .andExpect(jsonPath("$.projectedRevenue").value(120000))
                .andExpect(jsonPath("$.series[" + (tomorrow.getDayOfWeek().getValue() - 1) + "].cancelledGuests").value(3));
        var original = shop.settings();
        var json = mapper.valueToTree(original);
        ((com.fasterxml.jackson.databind.node.ObjectNode) json.get("settings")).put("interval", 30);
        try {
            mvc.perform(put("/api/v1/admin/shop").header("Authorization", admin)
                            .contentType("application/json").content(json.toString()))
                    .andExpect(status().isOk()).andExpect(jsonPath("$.settings.interval").value(30));
            var slots = bookings.slots(tomorrow, List.of("cut-basic"), 2);
            assertThat(slots).hasSize(24);
            assertThat(slots.get(1).available()).isFalse();
            assertThat(slots.get(2).available()).isTrue();
        } finally {
            shop.update(new SettingsRequest(shop.settings().revision(), original.settings()));
        }
        mvc.perform(post("/api/v1/auth/logout").header("Authorization", admin)).andExpect(status().isNoContent());
        mvc.perform(get("/api/v1/admin/shop").header("Authorization", admin)).andExpect(status().isUnauthorized());
    }
}
