package net.scholnick.lbdb.coverphoto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.Data;

import java.util.List;

/**
 * AbstractGoogleCoverClient - Abstract class for Google Books API clients that provides common functionality for finding cover images.
 */
public abstract class AbstractGoogleCoverClient implements CoverProvider {
    /** Find an image in the results that matches the book */
    protected final String findImage(BookResults results, CoverInquiry inquiry) {
        if (results.items() == null) return null;

        for (BookData data: results.items()) {
            VolumeInfo info = data.volumeInfo();
            if (info.getImageLinks() != null) {
                return info.getImageLinks().getImageURL();
            }
        }
        return null;
    }

    /** VolumeInfo - VolumeInfo from Google Books API */
    @Data
    @JsonIgnoreProperties(ignoreUnknown=true)
    public static final class VolumeInfo {
        private ImageLinks imageLinks;

        /** Returns the ISBN-13 identifier for this volume, or null if not found. */
        public record ImageLinks(String smallThumbnail, String thumbnail) {
            public String getImageURL() {
                return thumbnail != null ? thumbnail.replace("&edge=curl","") : smallThumbnail.replace("&edge=curl","");
            }
        }
    }

    public record BookResults(List<BookData> items) {}
    public record BookData(VolumeInfo volumeInfo) {}
}

