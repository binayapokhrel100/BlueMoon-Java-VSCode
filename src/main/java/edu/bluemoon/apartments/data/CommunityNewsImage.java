package edu.bluemoon.apartments.data;

public record CommunityNewsImage(
        byte[] data,
        String contentType
) {
}