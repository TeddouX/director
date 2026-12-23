package teddy.director.client.data.track;

import org.jetbrains.annotations.NotNull;

public record KeyframePair<T extends AbstractKeyframe>(
        @NotNull T before,
        @NotNull T after
) {}
