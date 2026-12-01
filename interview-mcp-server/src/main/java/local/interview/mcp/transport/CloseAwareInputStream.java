package local.interview.mcp.transport;

import java.io.FilterInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.concurrent.CountDownLatch;

public final class CloseAwareInputStream extends FilterInputStream {
    private final CountDownLatch endOfInput = new CountDownLatch(1);

    public CloseAwareInputStream(InputStream input) {
        super(input);
    }

    @Override
    public int read() throws IOException {
        return signalEndOfInput(super.read());
    }

    @Override
    public int read(byte[] buffer, int offset, int length) throws IOException {
        return signalEndOfInput(super.read(buffer, offset, length));
    }

    public void awaitEndOfInput() throws InterruptedException {
        endOfInput.await();
    }

    private int signalEndOfInput(int result) {
        if (result == -1) {
            endOfInput.countDown();
        }
        return result;
    }
}
