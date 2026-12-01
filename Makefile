GRADLEW := ./gradlew
PLUGINS := esp-idf \
           host-platform \
           web-embed

.PHONY: all $(PLUGINS)

all: $(PLUGINS)

$(PLUGINS):
	$(GRADLEW) :plugin-$@:check :plugin-$@:publishToMavenLocal
