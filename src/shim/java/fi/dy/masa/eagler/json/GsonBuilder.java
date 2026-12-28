package fi.dy.masa.eagler.json;

public class GsonBuilder {
    public GsonBuilder setPrettyPrinting() {
        return this;
    }

    public Gson create() {
        return new Gson();
    }
}
