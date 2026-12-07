//go:build !windows

package main
import "errors"
func launchUI()error{return errors.New("Графический интерфейс предназначен для Windows")}
