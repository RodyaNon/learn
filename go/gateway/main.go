package main

import (
	"log"
	"net/http"
)

func main() {
	gateway := loadConfig()
	http.HandleFunc("/backend", gateway.handleConfig)
	http.HandleFunc("/", gateway.handleProxy)
	http.HandleFunc("/login", gateway.handleLogin)
	log.Fatal(http.ListenAndServe("127.0.0.1:8080", nil))
}
