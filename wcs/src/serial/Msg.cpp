#include "Msg.h"

Msg::Msg(MessageType type, const String& content){
    this->type = type;
    this->content = content;
}

String Msg::getContent() const {
    return content;
}

MessageType Msg::getType() const {
    return type;
}
