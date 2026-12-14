package ru.rozhi.service;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import ru.rozhi.controller.dto.UploadUrlRequest;
import ru.rozhi.controller.dto.UploadUrlResponse;
import ru.rozhi.exception.BannerForbiddenException;
import ru.rozhi.exception.BannerNotFoundException;
import ru.rozhi.exception.ImageNotFoundException;
import ru.rozhi.exception.InvalidImageException;
import ru.rozhi.repository.BannerRepository;
import ru.rozhi.repository.model.Banner;
import ru.rozhi.repository.model.Image;
import ru.rozhi.repository.model.ImageStatus;
import ru.rozhi.service.dto.UploadedImageInfo;

import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;

@Service
public class ImageService {

    private static final Set<String> ALLOWED_IMAGE_TYPES = Set.of(
            "image/jpeg",
            "image/png",
            "image/webp"
    );

    @Autowired
    private BannerRepository bannerRepository;

    @Autowired
    private ImageStorageService imageStorageService;

    public UploadUrlResponse createUploadUrl(
            String bannerId,
            UploadUrlRequest request,
            String userId
    ) {

        Banner banner = bannerRepository.findById(bannerId)
                .orElseThrow(() -> new BannerNotFoundException(bannerId));

        if (!banner.getOwnerId().equals(userId)) {
            throw new BannerForbiddenException(bannerId);
        }

        if (isNotAllowedImage(request.contentType())) {
            throw new InvalidImageException("Image content type is not allowed: " + request.contentType());
        }

        String imageId =
                UUID.randomUUID().toString();

        String objectKey = bannerId + "/" + imageId;

        int position = banner.getImages().size();

        Image image = Image.builder()
                .id(imageId)
                .objectKey(objectKey)
                .position(position)
                .contentType(request.contentType())
                .status(ImageStatus.PENDING)
                .build();

        banner.getImages().add(image);

        bannerRepository.save(banner);

        String uploadUrl = imageStorageService.createUploadUrl(objectKey);

        return new UploadUrlResponse(imageId, objectKey, uploadUrl);
    }

    public void completeUpload(
            String bannerId,
            String imageId,
            String userId
    ) {

        Banner banner = bannerRepository.findById(bannerId)
                .orElseThrow(() -> new BannerNotFoundException(bannerId));

        if (!banner.getOwnerId().equals(userId)) {
            throw new BannerForbiddenException(bannerId);
        }

        Image image = banner.getImages()
                .stream()
                .filter(i -> i.getId().equals(imageId))
                .findFirst()
                .orElseThrow(() -> new ImageNotFoundException(bannerId, imageId));

        if (image.getStatus() == ImageStatus.UPLOADED) {
            return;
        }

        UploadedImageInfo stat = imageStorageService.getImageInfo(image.getObjectKey());

        if (stat.size() <= 0) {
            throw new InvalidImageException("Uploaded image size is " + stat.size());
        }

        String contentType = stat.contentType();

        if (isNotAllowedImage(contentType)) {

            imageStorageService.deleteImage(image.getObjectKey());

            throw new InvalidImageException("Uploaded image content type is not allowed: " + contentType);
        }

        image.setStatus(ImageStatus.UPLOADED);
        image.setSize(stat.size());
        image.setContentType(contentType);

        bannerRepository.save(banner);
    }

    public void deleteImage(String bannerId, String imageId, String userId) {
        Banner banner = bannerRepository.findById(bannerId)
                .orElseThrow(() -> new BannerNotFoundException(bannerId));

        if (!banner.getOwnerId().equals(userId)) {
            throw new BannerForbiddenException(bannerId);
        }

        List<Image> images = banner.getImages();

        Image image = images
                .stream()
                .filter(i -> i.getId().equals(imageId))
                .findFirst()
                .orElseThrow(() -> new ImageNotFoundException(bannerId, imageId));

        if (image.getStatus() == ImageStatus.PENDING) {
            return;
        }

        imageStorageService.deleteImage(image.getObjectKey());

        images.remove(image.getPosition().intValue());

        for (int i = image.getPosition(); i < images.size(); i++) {
            images.get(i).setPosition(i);
        }

        bannerRepository.save(banner);
    }

    private boolean isNotAllowedImage(String contentType) {
        if (contentType == null || contentType.isBlank()) {
            return true;
        }

        String normalized = contentType.split(";")[0].trim().toLowerCase(Locale.ROOT);
        return !ALLOWED_IMAGE_TYPES.contains(normalized);
    }
}
