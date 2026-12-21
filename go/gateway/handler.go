package main

import (
	"encoding/json"
	"fmt"
	"io"
	"log"
	"net/http"
	"net/http/httputil"
	"net/url"
	"os"
	"strings"
	"sync"
)

type Gateway struct {
	config   Config
	configMu sync.RWMutex
}

type Config struct {
	Backends map[string]string `json:"backends"`
	Username string            `json:"name"`
	Password string            `json:"password"`
}

func loadConfig() *Gateway {
	var config Config
	data, err := os.ReadFile("config.json")
	if err != nil {
		if !os.IsNotExist(err) {
			log.Fatal("读取配置失败:", err)
		}
	} else {
		if err := json.Unmarshal(data, &config); err != nil {
			log.Fatal("配置文件格式错误:", err)
		}
	}
	gateway := &Gateway{
		config: config,
	}
	return gateway
}

func (g *Gateway) handleLogin(w http.ResponseWriter, r *http.Request) {

}

func (g *Gateway) handleConfig(w http.ResponseWriter, r *http.Request) {
	body, err := io.ReadAll(r.Body)
	if err != nil {
		http.Error(w, "read body failed", http.StatusBadRequest)
		return
	}
	var next Config
	err = json.Unmarshal(body, &next)
	if err != nil {
		http.Error(w, "invalid JSON", http.StatusBadRequest)
		return
	}

	data, err := json.MarshalIndent(next, "", "  ")
	if err != nil {
		http.Error(w, "encode config failed", http.StatusInternalServerError)
		return
	}

	err = os.WriteFile("config.json", data, 0600)
	if err != nil {
		http.Error(w, "save config failed", http.StatusInternalServerError)
		return
	}

	g.configMu.Lock()
	g.config = next
	g.configMu.Unlock()
	fmt.Println(g.config)
}

func (g *Gateway) handleProxy(w http.ResponseWriter, r *http.Request) {
	path := strings.TrimPrefix(r.URL.Path, "/")
	key, _, _ := strings.Cut(path, "/")

	g.configMu.RLock()
	backend, ok := g.config.Backends[key]
	g.configMu.RUnlock()
	if !ok {
		http.NotFound(w, r)
		return
	}

	target, err := url.Parse(backend)
	if err != nil {
		log.Fatal(err)
	}
	proxy := httputil.NewSingleHostReverseProxy(target)
	proxy.ServeHTTP(w, r)
}
