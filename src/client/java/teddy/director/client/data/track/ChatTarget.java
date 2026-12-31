package teddy.director.client.data.track;

import teddy.director.client.data.TimelineData;
import teddy.director.client.data.track.property.AbstractPropertyTrack;
import teddy.director.client.data.track.property.ChatMessagesTrack;

import java.util.List;

public class ChatTarget extends AbstractTarget {
    public static final String ID = "chat";

    public ChatTarget(TimelineData parentTimeline) {
        super(parentTimeline);
    }

    @Override
    public String getID() {
        return ID;
    }

    @Override
    protected List<AbstractPropertyTrack<?>> initProperties() {
        return List.of(
                new ChatMessagesTrack(this, (ms, track) -> updateChatMessages(ms, (ChatMessagesTrack) track))
        );
    }

    private void updateChatMessages(long ms, ChatMessagesTrack track) {

    }
}
