package teddy.director.client.data.track;

import org.jetbrains.annotations.Nullable;

public record KeyframePair<T extends AbstractKeyframe>(
        @Nullable T before,
        @Nullable T after
) {}
