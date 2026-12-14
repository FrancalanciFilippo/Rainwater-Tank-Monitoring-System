#ifndef MSG_H
#define MSG_H

#include <Arduino.h>

enum MessageType {
    PERCENT,
    SWITCH_STATE,
    AUTOMATIC_COMMAND,
    ERROR
};

class Msg {
public:
    Msg(MessageType type, const String& content); 
    
    String getContent() const;
    MessageType getType() const;
    
private:
    String content;
    MessageType type;
};

#endif
