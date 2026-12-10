package com.github.piomin.controller;

import org.springframework.http.MediaType;
import org.springframework.http.codec.multipart.FilePart;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

@RestController
@RequestMapping("/test")
public class MainController {

    @GetMapping("/error")
    public Mono<String> fail() {
        return Mono.error(new IllegalStateException("Test error"));
    }

    @GetMapping(value = "/chunks", produces = MediaType.TEXT_PLAIN_VALUE)
    public Flux<String> chunks() {
        return Flux.just("a", "b", "c");
    }

    @GetMapping("/{id}")
    public Mono<String> findById(@PathVariable("id") Integer id) {
        return Mono.just("Hello-" + id);
    }

    @PostMapping
    public Mono<String> postWithId(@RequestBody Integer id) {
        return Mono.just("Hello-" + id);
    }

    @GetMapping("/req-param")
    public Mono<String> findByIdRequest(@RequestParam("id") Integer id) {
        return Mono.just("Hello-" + id);
    }

    @PostMapping(value = "/req-param", consumes = MediaType.APPLICATION_FORM_URLENCODED_VALUE)
    public Mono<String> postWithIdRequest(ServerWebExchange exchange) {
        return exchange.getFormData().map(form -> "Hello-" + form.getFirst("id"));
    }

    @PostMapping(value = "/form-data", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public Mono<String> handleFormData(@RequestPart("name") String name,
                                       @RequestPart("file") FilePart file) {
        return Mono.just(String.format("Received form data - Name: %s, File: %s", name, file.filename()));
    }
}
