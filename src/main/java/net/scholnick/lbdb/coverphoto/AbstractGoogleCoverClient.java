package net.scholnick.lbdb.coverphoto;

import net.scholnick.lbdb.external.GoogleDataProvider.*;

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
}

