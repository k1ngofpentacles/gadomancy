package dev.movingcastle.gadomancy.client;

import com.leclowndu93150.thaumaturge.content.research.book.ThaumonomiconClientOpener;

/**
 * Client-only entry for the Book of Knowledge's click: the host opens the Thaumonomicon screen from the client alone
 * ({@code ThaumonomiconClientOpener.open()}, no packet). The block calls this only on the logical client, so the server never loads
 * the host's screen class. The original's server-side sibling pass is dropped (the host has no equivalent; the book never awards research).
 */
public final class BookClient {
    private BookClient() {
    }

    public static void openThaumonomicon() {
        ThaumonomiconClientOpener.open();
    }
}
