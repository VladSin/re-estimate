package by.restimate.receipts.application;

import java.io.InputStream;

/**
 * Authorized receipt content ready to be streamed to the client.
 */
public record ReceiptDownload(InputStream content, String filename, String contentType, long size) {
}
