package com.pmbakery.controller;

import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;
import java.nio.file.*;
import java.util.*;

@RestController
@RequestMapping("/api/uploads/cake-reference")
public class UploadController {
    private final Path dir = Path.of("uploads", "cake-references").toAbsolutePath().normalize();
    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public Map<String, String> upload(@RequestParam("file") MultipartFile file) throws Exception {
        if (file.isEmpty() || file.getSize()> 5_000_000) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Image must be between 1 byte and 5 MB");
        byte[] bytes = file.getBytes();
        String ext;
        if (bytes.length> 3 && (bytes[0] & 255) == 0xff && (bytes[1] & 255) == 0xd8 && (bytes[2] & 255) == 0xff) ext = "jpg";
        else if (bytes.length> 8 && (bytes[0] & 255) == 0x89 && bytes[1] == 'P' && bytes[2] == 'N' && bytes[3] == 'G') ext = "png";
        else if (bytes.length> 12 && new String(bytes, 0, 4, java.nio.charset.StandardCharsets.US_ASCII).equals("RIFF") && new String(bytes, 8, 4, java.nio.charset.StandardCharsets.US_ASCII).equals("WEBP")) ext = "webp";
        else throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Only JPEG, PNG and WEBP images are accepted");
        Files.createDirectories(dir);
        String name = UUID.randomUUID() + "." + ext;
        Files.write(dir.resolve(name), bytes, StandardOpenOption.CREATE_NEW);
        return Map.of("url", "/api/uploads/cake-reference/" + name);
    }

    @GetMapping("/{name}")
    public ResponseEntity<byte[]> fetch(@PathVariable String name) throws Exception {
        if (!name.matches("[a-f0-9-]{36}\\.(jpg|png|webp)")) throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        Path path = dir.resolve(name).normalize();
        if (!path.startsWith(dir) || !Files.exists(path)) throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        MediaType type = name.endsWith(".png") ? MediaType.IMAGE_PNG : name.endsWith(".webp") ? MediaType.parseMediaType("image/webp") : MediaType.IMAGE_JPEG;
        return ResponseEntity.ok().contentType(type).cacheControl(CacheControl.noCache()).body(Files.readAllBytes(path));
    }
}
